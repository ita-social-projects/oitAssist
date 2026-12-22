package com.itasocialacademy.oitassist.evaluation.service;

import com.itasocialacademy.oitassist.competition.api.CompetitionFacade;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.ExecutionStatus;
import com.itasocialacademy.oitassist.competition.exceptions.TourNotFoundException;
import com.itasocialacademy.oitassist.core.enums.ErrorCode;
import com.itasocialacademy.oitassist.core.exceptions.AuthorizationException;
import com.itasocialacademy.oitassist.core.exceptions.ValidationException;
import com.itasocialacademy.oitassist.evaluation.api.dto.CriterionMark;
import com.itasocialacademy.oitassist.evaluation.api.dto.EvaluationResponse;
import com.itasocialacademy.oitassist.evaluation.api.dto.FileLink;
import com.itasocialacademy.oitassist.evaluation.api.dto.SubmissionForReview;
import com.itasocialacademy.oitassist.evaluation.api.dto.TaskFileLink;
import com.itasocialacademy.oitassist.evaluation.api.dto.TaskReviewResponse;
import com.itasocialacademy.oitassist.evaluation.dao.model.Evaluation;
import com.itasocialacademy.oitassist.evaluation.dao.model.EvaluationCriterionScore;
import com.itasocialacademy.oitassist.evaluation.dao.repository.EvaluationCriterionScoreRepository;
import com.itasocialacademy.oitassist.evaluation.dao.repository.EvaluationRepository;
import com.itasocialacademy.oitassist.evaluation.service.interfaces.ReviewService;
import com.itasocialacademy.oitassist.filemanager.api.FileManagerFacade;
import com.itasocialacademy.oitassist.filemanager.api.dto.FileDetailsDTO;
import com.itasocialacademy.oitassist.filemanager.dao.enums.FileRole;
import com.itasocialacademy.oitassist.filemanager.dao.enums.RelatedEntityType;
import com.itasocialacademy.oitassist.security.api.interfaces.SecurityFacade;
import com.itasocialacademy.oitassist.submission.api.SubmissionFacade;
import com.itasocialacademy.oitassist.submission.api.dto.SubmissionDetail;
import com.itasocialacademy.oitassist.task.api.TaskBodyFacade;
import com.itasocialacademy.oitassist.task.api.dto.TaskBodyDetail;
import com.itasocialacademy.oitassist.taskassignment.api.TaskAssignmentFacade;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.TaskAssignmentDetailDTO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {
    private static final double MIN_MARK = 0.0;
    private static final double MAX_MARK = 1.0;
    private static final String UNKNOWN_EMAIL = "unknown";

    private final EvaluationRepository evaluationRepository;
    private final EvaluationCriterionScoreRepository criterionScoreRepository;
    private final SubmissionFacade submissionFacade;
    private final TaskAssignmentFacade taskAssignmentFacade;
    private final CompetitionFacade competitionFacade;
    private final SecurityFacade securityFacade;
    private final FileManagerFacade fileManagerFacade;
    private final TaskBodyFacade taskBodyFacade;

    @Override
    @Transactional
    public EvaluationResponse evaluate(Long submissionId, List<CriterionMark> marks, String comment) {
        Long juryId = securityFacade.getCurrentUserId()
            .orElseThrow(() -> new AuthorizationException(
                "Not authenticated", ErrorCode.ACCESS_DENIED));
        String juryEmail = securityFacade.getCurrentUserEmail().orElse(UNKNOWN_EMAIL);
        log.debug("Jury {} ({}) evaluates submission {}", juryId, juryEmail, submissionId);

        SubmissionDetail submission = submissionFacade.getSubmissionById(submissionId);

        TaskAssignmentDetailDTO assignment =
            taskAssignmentFacade.findAssignmentById(submission.taskAssignmentId())
                .orElseThrow(() -> new ValidationException(
                    "Task assignment not found: " + submission.taskAssignmentId(),
                    ErrorCode.TASK_ASSIGNMENT_NOT_FOUND));

        validateTourInEvaluationPhase(assignment.tourId());

        Map<Long, CriterionDetailDTO> criteria = taskAssignmentFacade
            .findCriteriaByAssignmentId(assignment.id()).stream()
            .flatMap(group -> group.criteria().stream())
            .collect(Collectors.toMap(CriterionDetailDTO::id, Function.identity()));
        Map<Long, Double> newMarks = validateMarks(marks, criteria.keySet());
        double score = calculateScore(newMarks, criteria);

        Evaluation evaluation = evaluationRepository.findBySubmissionId(submissionId)
            .orElseGet(() -> Evaluation.builder().submissionId(submissionId).build());
        evaluation.setScore(score);
        evaluation.setComment(comment);
        Evaluation saved = evaluationRepository.save(evaluation);

        Map<Long, EvaluationCriterionScore> existing = criterionScoreRepository
            .findAllByEvaluationId(saved.getId()).stream()
            .collect(Collectors.toMap(EvaluationCriterionScore::getCriterionId, Function.identity()));

        List<EvaluationCriterionScore> toSave = new ArrayList<>();
        newMarks.forEach((criterionId, mark) -> {
            EvaluationCriterionScore current = existing.get(criterionId);
            Double oldMark = current != null ? current.getMark() : null;
            if (current == null) {
                current = EvaluationCriterionScore.builder()
                    .evaluationId(saved.getId()).criterionId(criterionId).build();
            }
            if (!mark.equals(oldMark)) {
                log.info("Jury {} ({}) changed mark {} -> {} for criterion {} of submission {}",
                    juryId, juryEmail, oldMark, mark, criterionId, submissionId);
            }
            current.setMark(mark);
            toSave.add(current);
        });
        criterionScoreRepository.saveAll(toSave);

        log.info("Jury {} ({}) set score {} for submission {}", juryId, juryEmail, score, submissionId);

        return new EvaluationResponse(saved.getSubmissionId(), saved.getScore(), saved.getComment(),
            toCriterionMarks(newMarks));
    }

    @Override
    @Transactional(readOnly = true)
    public TaskReviewResponse getTaskForReview(Long taskAssignmentId) {
        Long juryId = securityFacade.getCurrentUserId()
            .orElseThrow(() -> new AuthorizationException(
                "Not authenticated", ErrorCode.ACCESS_DENIED));
        String juryEmail = securityFacade.getCurrentUserEmail().orElse(UNKNOWN_EMAIL);

        TaskAssignmentDetailDTO assignment = taskAssignmentFacade.findAssignmentById(taskAssignmentId)
            .orElseThrow(() -> new ValidationException(
                "Task assignment not found: " + taskAssignmentId,
                ErrorCode.TASK_ASSIGNMENT_NOT_FOUND));

        String taskTitle = taskBodyFacade.findTaskBodyById(assignment.taskBodyId())
            .map(TaskBodyDetail::title)
            .orElse(null);

        List<TaskFileLink> taskFiles = fileManagerFacade
            .getFilesByEntity(RelatedEntityType.TASK, assignment.taskBodyId(),
                Set.of(FileRole.PROBLEM, FileRole.REFERENCE, FileRole.SOLUTION))
            .stream()
            .map(this::toTaskFileLink)
            .toList();

        List<SubmissionDetail> submissionDetails =
            submissionFacade.getSubmissionsByTaskAssignmentId(taskAssignmentId);

        List<Long> submissionIds = submissionDetails.stream()
            .map(SubmissionDetail::id)
            .toList();

        Map<Long, List<FileDetailsDTO>> filesBySubmission = fileManagerFacade
            .getFilesByEntities(RelatedEntityType.SUBMISSION, submissionIds, Set.of(FileRole.GENERIC));

        Map<Long, Evaluation> evaluations = evaluationRepository
            .findAllBySubmissionIdIn(submissionIds)
            .stream()
            .collect(Collectors.toMap(Evaluation::getSubmissionId, evaluation -> evaluation));

        Map<Long, Long> evaluationIdBySubmission = evaluations.values().stream()
            .collect(Collectors.toMap(Evaluation::getSubmissionId, Evaluation::getId));
        Map<Long, List<CriterionMark>> marksByEvaluation = criterionScoreRepository
            .findAllByEvaluationIdIn(evaluationIdBySubmission.values()).stream()
            .collect(Collectors.groupingBy(EvaluationCriterionScore::getEvaluationId,
                Collectors.mapping(s -> new CriterionMark(s.getCriterionId(), s.getMark()), Collectors.toList())));

        List<SubmissionForReview> submissions = submissionDetails.stream()
            .map(detail -> toSubmissionForReview(
                detail, evaluations, filesBySubmission, marksByEvaluation))
            .toList();

        log.info("Jury {} ({}) requested task assignment {} for review",
            juryId, juryEmail, taskAssignmentId);

        return new TaskReviewResponse(
            taskAssignmentId, taskTitle, assignment.maxPoints(),
            taskAssignmentFacade.findCriteriaByAssignmentId(taskAssignmentId), taskFiles, submissions);
    }

    private SubmissionForReview toSubmissionForReview(
        SubmissionDetail detail,
        Map<Long, Evaluation> evaluations,
        Map<Long, List<FileDetailsDTO>> filesBySubmission,
        Map<Long, List<CriterionMark>> marksByEvaluation) {
        Evaluation evaluation = evaluations.get(detail.id());
        List<CriterionMark> marks = evaluation != null
            ? marksByEvaluation.getOrDefault(evaluation.getId(), List.of())
            : List.of();
        List<FileLink> files = filesBySubmission
            .getOrDefault(detail.id(), List.of())
            .stream()
            .map(this::toFileLink)
            .toList();
        return new SubmissionForReview(
            detail.id(),
            evaluation != null ? evaluation.getScore() : null,
            evaluation != null ? evaluation.getComment() : null,
            marks,
            files);
    }

    private FileLink toFileLink(FileDetailsDTO file) {
        return new FileLink(file.id(), file.storedFilename(), file.url());
    }

    private TaskFileLink toTaskFileLink(FileDetailsDTO file) {
        return new TaskFileLink(file.id(), file.storedFilename(), file.url(), file.fileRole());
    }

    private void validateTourInEvaluationPhase(Long tourId) {
        ExecutionStatus status = competitionFacade.findTourById(tourId)
            .map(TourDetail::executionStatus)
            .orElseThrow(() -> new TourNotFoundException(tourId));

        if (status != ExecutionStatus.CLOSED) {
            throw new ValidationException(
                "Score can be set or changed only while the tour is in evaluation phase",
                ErrorCode.COMMON_VALIDATION_FAILED);
        }
    }

    /**
     * Checks that there is exactly one finite mark in [0, 1] for every criterion
     * and nothing else.
     */
    private Map<Long, Double> validateMarks(List<CriterionMark> marks, Set<Long> criterionIds) {
        if (criterionIds.isEmpty()) {
            throw new ValidationException(
                "Task assignment has no evaluation criteria", ErrorCode.COMMON_VALIDATION_FAILED);
        }
        Map<Long, Double> result = new LinkedHashMap<>();
        for (CriterionMark criterionMark : marks == null ? List.<CriterionMark>of() : marks) {
            Long criterionId = criterionMark == null ? null : criterionMark.criterionId();
            Double mark = criterionMark == null ? null : criterionMark.mark();
            if (criterionId == null || !criterionIds.contains(criterionId)) {
                throw new ValidationException(
                    "Unknown criterion: " + criterionId, ErrorCode.COMMON_VALIDATION_FAILED);
            }
            if (mark == null || !Double.isFinite(mark) || mark < MIN_MARK || mark > MAX_MARK) {
                throw new ValidationException(
                    "Mark must be between %s and %s".formatted(MIN_MARK, MAX_MARK),
                    ErrorCode.COMMON_VALIDATION_FAILED);
            }
            if (result.put(criterionId, mark) != null) {
                throw new ValidationException(
                    "Duplicate mark for criterion " + criterionId, ErrorCode.COMMON_VALIDATION_FAILED);
            }
        }
        if (!result.keySet().containsAll(criterionIds)) {
            throw new ValidationException(
                "A mark is required for every criterion", ErrorCode.COMMON_VALIDATION_FAILED);
        }
        return result;
    }

    private double calculateScore(Map<Long, Double> marks, Map<Long, CriterionDetailDTO> criteria) {
        return marks.entrySet().stream()
            .mapToDouble(entry -> criteria.get(entry.getKey()).weight() * entry.getValue())
            .sum();
    }

    private List<CriterionMark> toCriterionMarks(Map<Long, Double> marks) {
        return marks.entrySet().stream()
            .map(entry -> new CriterionMark(entry.getKey(), entry.getValue()))
            .toList();
    }
}
