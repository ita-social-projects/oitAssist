package com.itasocialacademy.oitassist.taskassignment.service;

import com.itasocialacademy.oitassist.competition.api.CompetitionFacade;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.ExecutionStatus;
import com.itasocialacademy.oitassist.competition.exceptions.CompetitionHierarchyValidationException;
import com.itasocialacademy.oitassist.competition.exceptions.TourNotFoundException;
import com.itasocialacademy.oitassist.core.enums.ErrorCode;
import com.itasocialacademy.oitassist.core.exceptions.AuthorizationException;
import com.itasocialacademy.oitassist.core.exceptions.NotFoundException;
import com.itasocialacademy.oitassist.security.api.interfaces.SecurityFacade;
import com.itasocialacademy.oitassist.task.api.TaskBodyFacade;
import com.itasocialacademy.oitassist.task.api.dto.TaskBodyDetail;
import com.itasocialacademy.oitassist.task.exceptions.TaskNotFoundException;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskAssignment;
import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskCriterion;
import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskCriterionGroup;
import com.itasocialacademy.oitassist.taskassignment.dao.repository.TaskAssignmentRepository;
import com.itasocialacademy.oitassist.taskassignment.dao.repository.TaskCriterionGroupRepository;
import com.itasocialacademy.oitassist.taskassignment.dao.repository.TaskCriterionRepository;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.exceptions.TaskAssignmentNotFoundException;
import com.itasocialacademy.oitassist.taskassignment.mapper.CriteriaMapper;
import com.itasocialacademy.oitassist.taskassignment.service.interfaces.CriteriaService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CriteriaServiceImpl implements CriteriaService {
    private static final String ADMIN_ROLE = "ADMIN";

    private final TaskAssignmentRepository taskAssignmentRepository;
    private final TaskCriterionGroupRepository groupRepository;
    private final TaskCriterionRepository criterionRepository;
    private final CriteriaMapper criteriaMapper;
    private final CompetitionFacade competitionFacade;
    private final TaskBodyFacade taskBodyFacade;
    private final SecurityFacade securityFacade;

    @Override
    @Transactional(readOnly = true)
    public List<CriterionGroupDetailDTO> getCriteria(Long taskAssignmentId) {
        if (!taskAssignmentRepository.existsById(taskAssignmentId)) {
            throw new TaskAssignmentNotFoundException(taskAssignmentId);
        }
        return groupRepository.findAllByTaskAssignmentIdOrderByPositionAscIdAsc(taskAssignmentId).stream()
            .map(criteriaMapper::toDetail)
            .toList();
    }

    @Override
    @Transactional
    public CriterionGroupDetailDTO createGroup(Long taskAssignmentId, CreateCriterionGroupRequestDTO request) {
        TaskAssignment assignment = loadModifiableAssignment(taskAssignmentId);

        int position = request.position() != null
            ? request.position()
            : groupRepository.findMaxPosition(taskAssignmentId) + 1;

        TaskCriterionGroup group = groupRepository.save(TaskCriterionGroup.builder()
            .taskAssignmentId(assignment.getId())
            .title(request.title())
            .position(position)
            .build());

        log.debug("Created criterion group {} for task assignment {}", group.getId(), taskAssignmentId);
        return criteriaMapper.toDetail(group);
    }

    @Override
    @Transactional
    public CriterionGroupDetailDTO updateGroup(Long groupId, UpdateCriterionGroupRequestDTO request) {
        TaskCriterionGroup group = findGroup(groupId);
        loadModifiableAssignment(group.getTaskAssignmentId());

        group.setTitle(request.title());
        if (request.position() != null) {
            group.setPosition(request.position());
        }

        log.debug("Updated criterion group {}", groupId);
        return criteriaMapper.toDetail(groupRepository.save(group));
    }

    @Override
    @Transactional
    public void deleteGroup(Long groupId) {
        TaskCriterionGroup group = findGroup(groupId);
        TaskAssignment assignment = loadModifiableAssignment(group.getTaskAssignmentId());

        groupRepository.delete(group);
        recalculateMaxPoints(assignment);

        log.debug("Deleted criterion group {}", groupId);
    }

    @Override
    @Transactional
    public CriterionDetailDTO createCriterion(CreateCriterionRequestDTO request) {
        TaskCriterionGroup group = findGroup(request.groupId());
        TaskAssignment assignment = loadModifiableAssignment(group.getTaskAssignmentId());

        int position = request.position() != null
            ? request.position()
            : criterionRepository.findMaxPosition(group.getId()) + 1;

        TaskCriterion criterion = TaskCriterion.builder()
            .title(request.title())
            .condition(request.condition())
            .weight(request.weight())
            .position(position)
            .build();
        group.addCriterion(criterion);

        TaskCriterion saved = criterionRepository.saveAndFlush(criterion);
        recalculateMaxPoints(assignment);

        log.debug("Created criterion {} in group {}", saved.getId(), group.getId());
        return criteriaMapper.toDetail(saved);
    }

    @Override
    @Transactional
    public CriterionDetailDTO updateCriterion(Long criterionId, UpdateCriterionRequestDTO request) {
        TaskCriterion criterion = findCriterion(criterionId);
        TaskAssignment assignment = loadModifiableAssignment(criterion.getGroup().getTaskAssignmentId());

        applyUpdate(criterion, request);

        TaskCriterion saved = criterionRepository.saveAndFlush(criterion);
        recalculateMaxPoints(assignment);

        log.debug("Updated criterion {}", criterionId);
        return criteriaMapper.toDetail(saved);
    }

    @Override
    @Transactional
    public void deleteCriterion(Long criterionId) {
        TaskCriterion criterion = findCriterion(criterionId);
        TaskAssignment assignment = loadModifiableAssignment(criterion.getGroup().getTaskAssignmentId());

        criterion.getGroup().removeCriterion(criterion);
        recalculateMaxPoints(assignment);

        log.debug("Deleted criterion {}", criterionId);
    }

    private void applyUpdate(TaskCriterion criterion, UpdateCriterionRequestDTO request) {
        criterion.setTitle(request.title());
        criterion.setCondition(request.condition());
        criterion.setWeight(request.weight());
        if (request.position() != null) {
            criterion.setPosition(request.position());
        }
    }

    private TaskCriterionGroup findGroup(Long groupId) {
        return groupRepository.findById(groupId)
            .orElseThrow(() -> new NotFoundException(
                "Criterion group not found: " + groupId, ErrorCode.ENTITY_NOT_FOUND));
    }

    private TaskCriterion findCriterion(Long criterionId) {
        return criterionRepository.findById(criterionId)
            .orElseThrow(() -> new NotFoundException(
                "Criterion not found: " + criterionId, ErrorCode.ENTITY_NOT_FOUND));
    }

    /**
     * Loads the assignment and verifies that the current user may change its
     * criteria: only an admin or an owner of the task, and only while the tour is
     * still scheduled.
     */
    private TaskAssignment loadModifiableAssignment(Long taskAssignmentId) {
        TaskAssignment assignment = taskAssignmentRepository.findById(taskAssignmentId)
            .orElseThrow(() -> new TaskAssignmentNotFoundException(taskAssignmentId));

        checkOwnerOrAdmin(assignment.getTaskBodyId());

        TourDetail tour = competitionFacade.findTourById(assignment.getTourId())
            .orElseThrow(() -> new TourNotFoundException(assignment.getTourId()));
        if (tour.executionStatus() != ExecutionStatus.SCHEDULED) {
            throw new CompetitionHierarchyValidationException(
                "Cannot change criteria. Tour has already started");
        }
        return assignment;
    }

    private void checkOwnerOrAdmin(Long taskBodyId) {
        if (securityFacade.hasRole(ADMIN_ROLE)) {
            return;
        }
        Long currentUserId = securityFacade.getCurrentUserId()
            .orElseThrow(() -> new AuthorizationException("User is not authenticated", ErrorCode.ACCESS_DENIED));
        TaskBodyDetail taskBody = taskBodyFacade.findTaskBodyById(taskBodyId)
            .orElseThrow(() -> new TaskNotFoundException(taskBodyId));
        if (taskBody.ownerIds() == null || !taskBody.ownerIds().contains(currentUserId)) {
            throw new AuthorizationException(
                "You do not have permission to this operation", ErrorCode.ACCESS_DENIED);
        }
    }

    private void recalculateMaxPoints(TaskAssignment assignment) {
        groupRepository.flush();
        assignment.setMaxPoints(groupRepository.sumWeightsByAssignmentId(assignment.getId()));
        taskAssignmentRepository.save(assignment);
    }
}
