package com.itasocialacademy.oitassist.evaluation.service;

import com.itasocialacademy.oitassist.competition.api.CompetitionFacade;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.ExecutionStatus;
import com.itasocialacademy.oitassist.competition.exceptions.TourNotFoundException;
import com.itasocialacademy.oitassist.core.exceptions.AuthorizationException;
import com.itasocialacademy.oitassist.core.exceptions.ValidationException;
import com.itasocialacademy.oitassist.evaluation.api.dto.CriterionMark;
import com.itasocialacademy.oitassist.evaluation.api.dto.EvaluationResponse;
import com.itasocialacademy.oitassist.evaluation.api.dto.TaskReviewResponse;
import com.itasocialacademy.oitassist.evaluation.dao.model.Evaluation;
import com.itasocialacademy.oitassist.evaluation.dao.model.EvaluationCriterionScore;
import com.itasocialacademy.oitassist.evaluation.dao.repository.EvaluationCriterionScoreRepository;
import com.itasocialacademy.oitassist.evaluation.dao.repository.EvaluationRepository;
import com.itasocialacademy.oitassist.filemanager.api.FileManagerFacade;
import com.itasocialacademy.oitassist.filemanager.api.dto.FileDetailsDTO;
import com.itasocialacademy.oitassist.filemanager.dao.enums.FileRole;
import com.itasocialacademy.oitassist.filemanager.dao.enums.RelatedEntityType;
import com.itasocialacademy.oitassist.security.api.interfaces.SecurityFacade;
import com.itasocialacademy.oitassist.submission.api.SubmissionFacade;
import com.itasocialacademy.oitassist.submission.api.dto.SubmissionDetail;
import com.itasocialacademy.oitassist.task.api.TaskBodyFacade;
import com.itasocialacademy.oitassist.taskassignment.api.TaskAssignmentFacade;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.TaskAssignmentDetailDTO;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    private static final Long SUBMISSION_ID = 100L;
    private static final Long ASSIGNMENT_ID = 10L;
    private static final Long TASK_BODY_ID = 5L;
    private static final Long TOUR_ID = 1L;
    private static final Long JURY_ID = 42L;
    private static final Double MAX_POINTS = 20.0;
    private static final Long CRITERION_A = 21L;
    private static final Long CRITERION_B = 22L;

    @Mock
    private EvaluationRepository evaluationRepository;

    @Mock
    private EvaluationCriterionScoreRepository criterionScoreRepository;

    @Mock
    private SubmissionFacade submissionFacade;

    @Mock
    private TaskAssignmentFacade taskAssignmentFacade;

    @Mock
    private CompetitionFacade competitionFacade;

    @Mock
    private SecurityFacade securityFacade;

    @Mock
    private FileManagerFacade fileManagerFacade;

    @Mock
    private TaskBodyFacade taskBodyFacade;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private SubmissionDetail submission;
    private TaskAssignmentDetailDTO assignment;

    @BeforeEach
    void setUp() {
        submission = SubmissionDetail.builder()
            .id(SUBMISSION_ID)
            .comment("my solution")
            .submittedAt(Instant.parse("2026-09-01T10:00:00Z"))
            .submittedBy(7L)
            .taskAssignmentId(ASSIGNMENT_ID)
            .build();

        assignment = new TaskAssignmentDetailDTO(
            ASSIGNMENT_ID, TASK_BODY_ID, TOUR_ID, null, MAX_POINTS, null);
    }

    // --- evaluate: happy paths ---

    @Test
    void evaluate_ShouldCalculateScoreFromWeightsAndMarks_WhenNoEvaluationExists() {
        stubEvaluateChain(ExecutionStatus.CLOSED);
        stubSaveAssigningId(1L);
        when(evaluationRepository.findBySubmissionId(SUBMISSION_ID)).thenReturn(Optional.empty());

        EvaluationResponse response = reviewService.evaluate(SUBMISSION_ID, marks(0.5, 1.0), "good");

        ArgumentCaptor<Evaluation> captor = ArgumentCaptor.forClass(Evaluation.class);
        verify(evaluationRepository).save(captor.capture());

        Evaluation saved = captor.getValue();
        assertAll(
            () -> assertEquals(SUBMISSION_ID, saved.getSubmissionId()),
            () -> assertEquals(17.5, saved.getScore(), "5 * 0.5 + 15 * 1.0"),
            () -> assertEquals("good", saved.getComment()),
            () -> assertEquals(SUBMISSION_ID, response.submissionId()),
            () -> assertEquals(17.5, response.score()),
            () -> assertEquals("good", response.comment()),
            () -> assertEquals(marks(0.5, 1.0), response.marks()));
    }

    @Test
    void evaluate_ShouldPersistOneRowPerCriterion_WhenNoEvaluationExists() {
        stubEvaluateChain(ExecutionStatus.CLOSED);
        stubSaveAssigningId(1L);
        when(evaluationRepository.findBySubmissionId(SUBMISSION_ID)).thenReturn(Optional.empty());

        reviewService.evaluate(SUBMISSION_ID, marks(0.25, 0.75), null);

        List<EvaluationCriterionScore> rows = capturePersistedMarks();
        assertAll(
            () -> assertEquals(2, rows.size()),
            () -> assertEquals(1L, rows.get(0).getEvaluationId()),
            () -> assertEquals(CRITERION_A, rows.get(0).getCriterionId()),
            () -> assertEquals(0.25, rows.get(0).getMark()),
            () -> assertEquals(CRITERION_B, rows.get(1).getCriterionId()),
            () -> assertEquals(0.75, rows.get(1).getMark()));
    }

    @Test
    void evaluate_ShouldUpdateExistingEvaluationAndMarks_WhenAlreadyEvaluated() {
        Evaluation existing = Evaluation.builder()
            .id(1L)
            .submissionId(SUBMISSION_ID)
            .score(4.0)
            .comment("old")
            .build();
        EvaluationCriterionScore oldA = EvaluationCriterionScore.builder()
            .id(11L).evaluationId(1L).criterionId(CRITERION_A).mark(0.2).build();
        EvaluationCriterionScore oldB = EvaluationCriterionScore.builder()
            .id(12L).evaluationId(1L).criterionId(CRITERION_B).mark(0.2).build();

        stubEvaluateChain(ExecutionStatus.CLOSED);
        stubSaveAssigningId(1L);
        when(evaluationRepository.findBySubmissionId(SUBMISSION_ID)).thenReturn(Optional.of(existing));
        when(criterionScoreRepository.findAllByEvaluationId(1L)).thenReturn(List.of(oldA, oldB));

        EvaluationResponse response = reviewService.evaluate(SUBMISSION_ID, marks(1.0, 0.0), "better");

        List<EvaluationCriterionScore> rows = capturePersistedMarks();
        assertAll(
            () -> assertEquals(5.0, response.score()),
            () -> assertEquals(5.0, existing.getScore()),
            () -> assertEquals("better", existing.getComment()),
            () -> assertEquals(11L, rows.get(0).getId(), "Existing mark rows must be updated, not duplicated"),
            () -> assertEquals(1.0, rows.get(0).getMark()),
            () -> assertEquals(12L, rows.get(1).getId()),
            () -> assertEquals(0.0, rows.get(1).getMark()));
    }

    @Test
    void evaluate_ShouldAcceptBoundaryMarks_WhenMarksAreZeroOrOne() {
        stubEvaluateChain(ExecutionStatus.CLOSED);
        stubSaveAssigningId(1L);
        when(evaluationRepository.findBySubmissionId(SUBMISSION_ID)).thenReturn(Optional.empty());

        assertAll(
            () -> assertEquals(0.0, reviewService.evaluate(SUBMISSION_ID, marks(0.0, 0.0), null).score()),
            () -> assertEquals(20.0, reviewService.evaluate(SUBMISSION_ID, marks(1.0, 1.0), null).score()));
    }

    @Test
    void evaluate_ShouldIgnoreCriterion_WhenItsWeightIsZero() {
        List<CriterionGroupDetailDTO> withZeroWeight = List.of(new CriterionGroupDetailDTO(1L, "Group", 0, List.of(
            new CriterionDetailDTO(CRITERION_A, "A", null, 0.0, 0),
            new CriterionDetailDTO(CRITERION_B, "B", null, 10.0, 1))));
        stubEvaluateChain(ExecutionStatus.CLOSED, withZeroWeight);
        stubSaveAssigningId(1L);
        when(evaluationRepository.findBySubmissionId(SUBMISSION_ID)).thenReturn(Optional.empty());

        EvaluationResponse response = reviewService.evaluate(SUBMISSION_ID, marks(1.0, 0.5), null);

        assertEquals(5.0, response.score());
    }

    @Test
    void evaluate_ShouldAcceptMarksInAnyOrder_WhenAllCriteriaAreCovered() {
        stubEvaluateChain(ExecutionStatus.CLOSED);
        stubSaveAssigningId(1L);
        when(evaluationRepository.findBySubmissionId(SUBMISSION_ID)).thenReturn(Optional.empty());

        List<CriterionMark> reversed = List.of(
            new CriterionMark(CRITERION_B, 1.0), new CriterionMark(CRITERION_A, 0.0));

        assertEquals(15.0, reviewService.evaluate(SUBMISSION_ID, reversed, null).score());
    }

    // --- evaluate: mark validation ---

    @Test
    void evaluate_ShouldThrowValidationException_WhenMarkExceedsOne() {
        stubEvaluateChain(ExecutionStatus.CLOSED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(1.1, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenMarkIsNegative() {
        stubEvaluateChain(ExecutionStatus.CLOSED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(-0.1, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenMarkIsNotFinite() {
        stubEvaluateChain(ExecutionStatus.CLOSED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(Double.NaN, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenMarkIsNull() {
        stubEvaluateChain(ExecutionStatus.CLOSED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(null, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenCriterionDoesNotBelongToAssignment() {
        stubEvaluateChain(ExecutionStatus.CLOSED);
        List<CriterionMark> foreign = List.of(
            new CriterionMark(CRITERION_A, 0.5), new CriterionMark(CRITERION_B, 0.5),
            new CriterionMark(999L, 0.5));

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, foreign, null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenCriterionIsMarkedTwice() {
        stubEvaluateChain(ExecutionStatus.CLOSED);
        List<CriterionMark> duplicated = List.of(
            new CriterionMark(CRITERION_A, 0.5), new CriterionMark(CRITERION_A, 0.6),
            new CriterionMark(CRITERION_B, 0.5));

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, duplicated, null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenACriterionHasNoMark() {
        stubEvaluateChain(ExecutionStatus.CLOSED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, List.of(new CriterionMark(CRITERION_A, 0.5)), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenMarksAreNull() {
        stubEvaluateChain(ExecutionStatus.CLOSED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, null, null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenAssignmentHasNoCriteria() {
        stubEvaluateChain(ExecutionStatus.CLOSED, List.of());

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, List.of(), null));

        verifyNothingSaved();
    }

    // --- evaluate: tour phase ---

    @Test
    void evaluate_ShouldThrowValidationException_WhenTourIsNotInEvaluationPhase() {
        stubEvaluateChainUntilTour(ExecutionStatus.FINISHED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(0.5, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowValidationException_WhenTourIsStillScheduled() {
        stubEvaluateChainUntilTour(ExecutionStatus.SCHEDULED);

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(0.5, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowTourNotFoundException_WhenTourDoesNotExist() {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(JURY_ID));
        when(submissionFacade.getSubmissionById(SUBMISSION_ID)).thenReturn(submission);
        when(taskAssignmentFacade.findAssignmentById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.empty());

        assertThrows(TourNotFoundException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(0.5, 0.5), null));

        verifyNothingSaved();
    }

    // --- evaluate: lookups and auth ---

    @Test
    void evaluate_ShouldThrowValidationException_WhenAssignmentNotFound() {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(JURY_ID));
        when(submissionFacade.getSubmissionById(SUBMISSION_ID)).thenReturn(submission);
        when(taskAssignmentFacade.findAssignmentById(ASSIGNMENT_ID)).thenReturn(Optional.empty());

        assertThrows(ValidationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(0.5, 0.5), null));

        verifyNothingSaved();
    }

    @Test
    void evaluate_ShouldThrowAuthorizationException_WhenUserIsNotAuthenticated() {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.empty());

        assertThrows(AuthorizationException.class,
            () -> reviewService.evaluate(SUBMISSION_ID, marks(0.5, 0.5), null));

        verifyNothingSaved();
    }

    // --- getTaskForReview ---

    @Test
    void getTaskForReview_ShouldExposeStoredFilenames_WhenSubmissionHasFiles() {
        FileDetailsDTO submissionFile = new FileDetailsDTO(
            200L, "ivan-solution.docx", "a1b2c3d4.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            1024L, FileRole.GENERIC.name(), "/api/v1/files/200");

        stubTaskForReviewChain(List.of(submission), Map.of(SUBMISSION_ID, List.of(submissionFile)));
        when(evaluationRepository.findAllBySubmissionIdIn(List.of(SUBMISSION_ID)))
            .thenReturn(List.of());

        TaskReviewResponse response = reviewService.getTaskForReview(ASSIGNMENT_ID);

        assertAll(
            () -> assertEquals(ASSIGNMENT_ID, response.taskAssignmentId()),
            () -> assertEquals(MAX_POINTS, response.maxPoints()),
            () -> assertEquals(criteriaGroups(), response.criteriaGroups()),
            () -> assertEquals(1, response.submissions().size()),
            () -> assertEquals("a1b2c3d4.docx",
                response.submissions().getFirst().files().getFirst().storedFilename(),
                "Jury must see the opaque stored filename, not the participant's own"));
    }

    @Test
    void getTaskForReview_ShouldReturnNullScore_WhenSubmissionIsNotEvaluatedYet() {
        stubTaskForReviewChain(List.of(submission), Map.of());
        when(evaluationRepository.findAllBySubmissionIdIn(List.of(SUBMISSION_ID)))
            .thenReturn(List.of());

        TaskReviewResponse response = reviewService.getTaskForReview(ASSIGNMENT_ID);

        assertAll(
            () -> assertNull(response.submissions().getFirst().score()),
            () -> assertNull(response.submissions().getFirst().comment()));
    }

    @Test
    void getTaskForReview_ShouldReturnStoredScore_WhenSubmissionIsEvaluated() {
        Evaluation evaluation = Evaluation.builder()
            .id(1L)
            .submissionId(SUBMISSION_ID)
            .score(4.5)
            .comment("ok")
            .build();

        stubTaskForReviewChain(List.of(submission), Map.of());
        when(evaluationRepository.findAllBySubmissionIdIn(List.of(SUBMISSION_ID)))
            .thenReturn(List.of(evaluation));

        TaskReviewResponse response = reviewService.getTaskForReview(ASSIGNMENT_ID);

        assertAll(
            () -> assertEquals(4.5, response.submissions().getFirst().score()),
            () -> assertEquals("ok", response.submissions().getFirst().comment()));
    }

    @Test
    void getTaskForReview_ShouldReturnMarksPerCriterion_WhenSubmissionIsEvaluated() {
        Evaluation evaluation = Evaluation.builder()
            .id(1L).submissionId(SUBMISSION_ID).score(17.5).comment("ok").build();

        stubTaskForReviewChain(List.of(submission), Map.of());
        when(evaluationRepository.findAllBySubmissionIdIn(List.of(SUBMISSION_ID)))
            .thenReturn(List.of(evaluation));
        when(criterionScoreRepository.findAllByEvaluationIdIn(any())).thenReturn(List.of(
            EvaluationCriterionScore.builder().evaluationId(1L).criterionId(CRITERION_A).mark(0.5).build(),
            EvaluationCriterionScore.builder().evaluationId(1L).criterionId(CRITERION_B).mark(1.0).build()));

        TaskReviewResponse response = reviewService.getTaskForReview(ASSIGNMENT_ID);

        assertEquals(marks(0.5, 1.0), response.submissions().getFirst().marks());
    }

    @Test
    void getTaskForReview_ShouldReturnNoMarks_WhenSubmissionIsNotEvaluatedYet() {
        stubTaskForReviewChain(List.of(submission), Map.of());
        when(evaluationRepository.findAllBySubmissionIdIn(List.of(SUBMISSION_ID)))
            .thenReturn(List.of());

        TaskReviewResponse response = reviewService.getTaskForReview(ASSIGNMENT_ID);

        assertEquals(List.of(), response.submissions().getFirst().marks());
    }

    @Test
    void getTaskForReview_ShouldThrowValidationException_WhenAssignmentNotFound() {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(JURY_ID));
        when(taskAssignmentFacade.findAssignmentById(ASSIGNMENT_ID)).thenReturn(Optional.empty());

        assertThrows(ValidationException.class, () -> reviewService.getTaskForReview(ASSIGNMENT_ID));
    }

    // --- helpers ---

    private void stubEvaluateChain(ExecutionStatus status) {
        stubEvaluateChain(status, criteriaGroups());
    }

    private void stubEvaluateChain(ExecutionStatus status, List<CriterionGroupDetailDTO> groups) {
        stubEvaluateChainUntilTour(status);
        when(taskAssignmentFacade.findCriteriaByAssignmentId(ASSIGNMENT_ID)).thenReturn(groups);
    }

    private void stubEvaluateChainUntilTour(ExecutionStatus status) {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(JURY_ID));
        when(submissionFacade.getSubmissionById(SUBMISSION_ID)).thenReturn(submission);
        when(taskAssignmentFacade.findAssignmentById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.of(tour(status)));
    }

    private void stubSaveAssigningId(Long id) {
        when(evaluationRepository.save(any())).thenAnswer(call -> {
            Evaluation evaluation = call.getArgument(0);
            if (evaluation.getId() == null) {
                evaluation.setId(id);
            }
            return evaluation;
        });
    }

    private List<EvaluationCriterionScore> capturePersistedMarks() {
        ArgumentCaptor<List<EvaluationCriterionScore>> captor = ArgumentCaptor.captor();
        verify(criterionScoreRepository, atLeastOnce()).saveAll(captor.capture());
        return captor.getValue();
    }

    private void verifyNothingSaved() {
        verify(evaluationRepository, never()).save(any());
        verify(criterionScoreRepository, never()).saveAll(any());
    }

    private static List<CriterionMark> marks(Double markA, Double markB) {
        return List.of(new CriterionMark(CRITERION_A, markA), new CriterionMark(CRITERION_B, markB));
    }

    /** One group with two criteria weighing 5 and 15, so the maximum is 20. */
    private static List<CriterionGroupDetailDTO> criteriaGroups() {
        return List.of(new CriterionGroupDetailDTO(1L, "Group", 0, List.of(
            new CriterionDetailDTO(CRITERION_A, "A", "condition A", 5.0, 0),
            new CriterionDetailDTO(CRITERION_B, "B", null, 15.0, 1))));
    }

    private void stubTaskForReviewChain(
        List<SubmissionDetail> submissions,
        Map<Long, List<FileDetailsDTO>> filesBySubmission) {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(JURY_ID));
        when(taskAssignmentFacade.findAssignmentById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));
        when(taskAssignmentFacade.findCriteriaByAssignmentId(ASSIGNMENT_ID)).thenReturn(criteriaGroups());
        when(taskBodyFacade.findTaskBodyById(TASK_BODY_ID)).thenReturn(Optional.empty());
        when(fileManagerFacade.getFilesByEntity(
            RelatedEntityType.TASK, TASK_BODY_ID,
            Set.of(FileRole.PROBLEM, FileRole.REFERENCE, FileRole.SOLUTION)))
            .thenReturn(List.of());
        when(submissionFacade.getSubmissionsByTaskAssignmentId(ASSIGNMENT_ID)).thenReturn(submissions);
        when(fileManagerFacade.getFilesByEntities(
            eq(RelatedEntityType.SUBMISSION), anyList(), eq(Set.of(FileRole.GENERIC))))
            .thenReturn(filesBySubmission);
    }

    private TourDetail tour(ExecutionStatus status) {
        return TourDetail.builder()
            .id(TOUR_ID)
            .stageId(1L)
            .title("Tour 1")
            .executionStatus(status)
            .build();
    }
}