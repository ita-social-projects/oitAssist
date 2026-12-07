package com.itasocialacademy.oitassist.taskassignment.service;

import com.itasocialacademy.oitassist.competition.api.CompetitionFacade;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.ExecutionStatus;
import com.itasocialacademy.oitassist.competition.exceptions.CompetitionHierarchyValidationException;
import com.itasocialacademy.oitassist.core.exceptions.AuthorizationException;
import com.itasocialacademy.oitassist.core.exceptions.NotFoundException;
import com.itasocialacademy.oitassist.security.api.interfaces.SecurityFacade;
import com.itasocialacademy.oitassist.task.api.TaskBodyFacade;
import com.itasocialacademy.oitassist.task.api.dto.TaskBodyDetail;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CriteriaServiceImplTest {
    private static final Long ASSIGNMENT_ID = 1L;
    private static final Long TASK_BODY_ID = 3L;
    private static final Long TOUR_ID = 10L;
    private static final Long GROUP_ID = 5L;
    private static final Long CRITERION_ID = 7L;
    private static final Long OWNER_ID = 100L;
    private static final Long OTHER_USER_ID = 200L;

    @Mock
    private TaskAssignmentRepository taskAssignmentRepository;
    @Mock
    private TaskCriterionGroupRepository groupRepository;
    @Mock
    private TaskCriterionRepository criterionRepository;
    @Spy
    private CriteriaMapper criteriaMapper = Mappers.getMapper(CriteriaMapper.class);
    @Mock
    private CompetitionFacade competitionFacade;
    @Mock
    private TaskBodyFacade taskBodyFacade;
    @Mock
    private SecurityFacade securityFacade;

    @InjectMocks
    private CriteriaServiceImpl criteriaService;

    private TaskAssignment assignment;
    private TaskCriterionGroup group;
    private TaskCriterion criterion;

    @BeforeEach
    void setUp() {
        assignment = TaskAssignment.builder()
            .id(ASSIGNMENT_ID).taskBodyId(TASK_BODY_ID).tourId(TOUR_ID).maxPoints(0.0).build();
        group = TaskCriterionGroup.builder()
            .id(GROUP_ID).taskAssignmentId(ASSIGNMENT_ID).title("Form Lego").position(0)
            .criteria(new ArrayList<>()).build();
        criterion = TaskCriterion.builder()
            .id(CRITERION_ID).title("Shape").condition("Correct shape").weight(2.5).position(0).build();
        group.addCriterion(criterion);

        lenient().when(taskAssignmentRepository.findById(ASSIGNMENT_ID)).thenReturn(Optional.of(assignment));
        lenient().when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        lenient().when(criterionRepository.findById(CRITERION_ID)).thenReturn(Optional.of(criterion));
        lenient().when(competitionFacade.findTourById(TOUR_ID))
            .thenReturn(Optional.of(tour(ExecutionStatus.SCHEDULED)));
        lenient().when(groupRepository.save(any(TaskCriterionGroup.class))).thenAnswer(call -> call.getArgument(0));
        lenient().when(criterionRepository.saveAndFlush(any(TaskCriterion.class)))
            .thenAnswer(call -> call.getArgument(0));
    }

    // --- getCriteria ---

    @Test
    void getCriteria_ShouldReturnGroupsWithCriteria() {
        when(taskAssignmentRepository.existsById(ASSIGNMENT_ID)).thenReturn(true);
        when(groupRepository.findAllByTaskAssignmentIdOrderByPositionAscIdAsc(ASSIGNMENT_ID))
            .thenReturn(List.of(group));

        List<CriterionGroupDetailDTO> result = criteriaService.getCriteria(ASSIGNMENT_ID);

        assertAll(
            () -> assertEquals(1, result.size()),
            () -> assertEquals("Form Lego", result.getFirst().title()),
            () -> assertEquals(new CriterionDetailDTO(CRITERION_ID, "Shape", "Correct shape", 2.5, 0),
                result.getFirst().criteria().getFirst()));
    }

    @Test
    void getCriteria_ShouldThrowNotFound_WhenAssignmentDoesNotExist() {
        when(taskAssignmentRepository.existsById(99L)).thenReturn(false);

        assertThrows(TaskAssignmentNotFoundException.class, () -> criteriaService.getCriteria(99L));
    }

    // --- groups ---

    @Test
    void createGroup_ShouldAppendToEnd_WhenPositionIsOmitted() {
        asAdmin();
        when(groupRepository.findMaxPosition(ASSIGNMENT_ID)).thenReturn(2);

        CriterionGroupDetailDTO result =
            criteriaService.createGroup(ASSIGNMENT_ID, new CreateCriterionGroupRequestDTO("Form Search", null));

        assertAll(
            () -> assertEquals("Form Search", result.title()),
            () -> assertEquals(3, result.position()));
    }

    @Test
    void createGroup_ShouldUseGivenPosition() {
        asAdmin();

        CriterionGroupDetailDTO result =
            criteriaService.createGroup(ASSIGNMENT_ID, new CreateCriterionGroupRequestDTO("Form Search", 1));

        assertEquals(1, result.position());
    }

    @Test
    void createGroup_ShouldThrowAuthorization_WhenUserIsNotOwnerOrAdmin() {
        asUser(OTHER_USER_ID, Set.of(OWNER_ID));

        assertThrows(AuthorizationException.class,
            () -> criteriaService.createGroup(ASSIGNMENT_ID, new CreateCriterionGroupRequestDTO("X", null)));

        verify(groupRepository, never()).save(any());
    }

    @Test
    void createGroup_ShouldSucceed_WhenUserIsTaskOwner() {
        asUser(OWNER_ID, Set.of(OWNER_ID));

        CriterionGroupDetailDTO result =
            criteriaService.createGroup(ASSIGNMENT_ID, new CreateCriterionGroupRequestDTO("X", 0));

        assertEquals("X", result.title());
    }

    @Test
    void createGroup_ShouldThrowValidation_WhenTourHasStarted() {
        asAdmin();
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.of(tour(ExecutionStatus.IN_PROGRESS)));

        assertThrows(CompetitionHierarchyValidationException.class,
            () -> criteriaService.createGroup(ASSIGNMENT_ID, new CreateCriterionGroupRequestDTO("X", null)));

        verify(groupRepository, never()).save(any());
    }

    @Test
    void createGroup_ShouldThrowNotFound_WhenAssignmentDoesNotExist() {
        when(taskAssignmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(TaskAssignmentNotFoundException.class,
            () -> criteriaService.createGroup(99L, new CreateCriterionGroupRequestDTO("X", null)));
    }

    @Test
    void updateGroup_ShouldChangeTitleAndPosition() {
        asAdmin();

        CriterionGroupDetailDTO result =
            criteriaService.updateGroup(GROUP_ID, new UpdateCriterionGroupRequestDTO("Renamed", 4));

        assertAll(
            () -> assertEquals("Renamed", result.title()),
            () -> assertEquals(4, result.position()));
    }

    @Test
    void updateGroup_ShouldKeepPosition_WhenPositionIsOmitted() {
        asAdmin();

        CriterionGroupDetailDTO result =
            criteriaService.updateGroup(GROUP_ID, new UpdateCriterionGroupRequestDTO("Renamed", null));

        assertEquals(0, result.position());
    }

    @Test
    void updateGroup_ShouldThrowNotFound_WhenGroupDoesNotExist() {
        when(groupRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
            () -> criteriaService.updateGroup(99L, new UpdateCriterionGroupRequestDTO("X", null)));
    }

    @Test
    void deleteGroup_ShouldDeleteAndRecalculateMaxPoints() {
        asAdmin();
        assignment.setMaxPoints(2.5);
        when(groupRepository.sumWeightsByAssignmentId(ASSIGNMENT_ID)).thenReturn(0.0);

        criteriaService.deleteGroup(GROUP_ID);

        verify(groupRepository).delete(group);
        assertEquals(0.0, assignment.getMaxPoints());
    }

    @Test
    void deleteGroup_ShouldThrowValidation_WhenTourHasStarted() {
        asAdmin();
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.of(tour(ExecutionStatus.CLOSED)));

        assertThrows(CompetitionHierarchyValidationException.class, () -> criteriaService.deleteGroup(GROUP_ID));

        verify(groupRepository, never()).delete(any());
    }

    // --- criteria ---

    @Test
    void createCriterion_ShouldSaveAndRecalculateMaxPointsAsSumOfWeights() {
        asAdmin();
        when(criterionRepository.findMaxPosition(GROUP_ID)).thenReturn(0);
        when(groupRepository.sumWeightsByAssignmentId(ASSIGNMENT_ID)).thenReturn(6.5);

        CriterionDetailDTO result = criteriaService.createCriterion(
            new CreateCriterionRequestDTO(GROUP_ID, "Colour", "Right colour", 4.0, null));

        assertAll(
            () -> assertEquals("Colour", result.title()),
            () -> assertEquals(4.0, result.weight()),
            () -> assertEquals(1, result.position()),
            () -> assertEquals(6.5, assignment.getMaxPoints()),
            () -> assertEquals(2, group.getCriteria().size()));
        verify(taskAssignmentRepository).save(assignment);
    }

    @Test
    void createCriterion_ShouldAcceptZeroWeight() {
        asAdmin();
        when(groupRepository.sumWeightsByAssignmentId(ASSIGNMENT_ID)).thenReturn(2.5);

        CriterionDetailDTO result = criteriaService.createCriterion(
            new CreateCriterionRequestDTO(GROUP_ID, "Ignored", null, 0.0, 5));

        assertAll(
            () -> assertEquals(0.0, result.weight()),
            () -> assertEquals(2.5, assignment.getMaxPoints()));
    }

    @Test
    void createCriterion_ShouldThrowNotFound_WhenGroupDoesNotExist() {
        when(groupRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> criteriaService.createCriterion(
            new CreateCriterionRequestDTO(99L, "X", null, 1.0, null)));

        verify(criterionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCriterion_ShouldThrowAuthorization_WhenUserIsNotOwnerOrAdmin() {
        asUser(OTHER_USER_ID, Set.of(OWNER_ID));

        assertThrows(AuthorizationException.class, () -> criteriaService.createCriterion(
            new CreateCriterionRequestDTO(GROUP_ID, "X", null, 1.0, null)));

        verify(criterionRepository, never()).saveAndFlush(any());
        verify(taskAssignmentRepository, never()).save(any());
    }

    @Test
    void createCriterion_ShouldThrowValidation_WhenTourHasStarted() {
        asAdmin();
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.of(tour(ExecutionStatus.FINISHED)));

        assertThrows(CompetitionHierarchyValidationException.class, () -> criteriaService.createCriterion(
            new CreateCriterionRequestDTO(GROUP_ID, "X", null, 1.0, null)));

        verify(criterionRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCriterion_ShouldChangeFieldsAndRecalculateMaxPoints() {
        asAdmin();
        when(groupRepository.sumWeightsByAssignmentId(ASSIGNMENT_ID)).thenReturn(10.0);

        CriterionDetailDTO result = criteriaService.updateCriterion(
            CRITERION_ID, new UpdateCriterionRequestDTO("Shape v2", "New condition", 10.0, 3));

        assertAll(
            () -> assertEquals("Shape v2", result.title()),
            () -> assertEquals("New condition", result.condition()),
            () -> assertEquals(10.0, result.weight()),
            () -> assertEquals(3, result.position()),
            () -> assertEquals(10.0, assignment.getMaxPoints()));
    }

    @Test
    void updateCriterion_ShouldThrowAuthorization_WhenUserIsNotOwnerOrAdmin() {
        asUser(OTHER_USER_ID, Set.of(OWNER_ID));

        assertThrows(AuthorizationException.class, () -> criteriaService.updateCriterion(
            CRITERION_ID, new UpdateCriterionRequestDTO("X", null, 1.0, null)));

        assertEquals(2.5, criterion.getWeight(), "Rejected update must not change the criterion");
    }

    @Test
    void updateCriterion_ShouldThrowNotFound_WhenCriterionDoesNotExist() {
        when(criterionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> criteriaService.updateCriterion(
            99L, new UpdateCriterionRequestDTO("X", null, 1.0, null)));
    }

    @Test
    void deleteCriterion_ShouldRemoveAndRecalculateMaxPoints() {
        asAdmin();
        assignment.setMaxPoints(2.5);
        when(groupRepository.sumWeightsByAssignmentId(ASSIGNMENT_ID)).thenReturn(0.0);

        criteriaService.deleteCriterion(CRITERION_ID);

        assertAll(
            () -> assertEquals(0, group.getCriteria().size()),
            () -> assertEquals(0.0, assignment.getMaxPoints()));
        verify(taskAssignmentRepository).save(assignment);
    }

    @Test
    void deleteCriterion_ShouldThrowValidation_WhenTourHasStarted() {
        asAdmin();
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.of(tour(ExecutionStatus.IN_PROGRESS)));

        assertThrows(CompetitionHierarchyValidationException.class,
            () -> criteriaService.deleteCriterion(CRITERION_ID));

        assertEquals(1, group.getCriteria().size());
    }

    // --- helpers ---

    private void asAdmin() {
        when(securityFacade.hasRole("ADMIN")).thenReturn(true);
    }

    private void asUser(Long userId, Set<Long> taskOwnerIds) {
        when(securityFacade.hasRole("ADMIN")).thenReturn(false);
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(userId));
        when(taskBodyFacade.findTaskBodyById(TASK_BODY_ID)).thenReturn(Optional.of(
            TaskBodyDetail.builder().id(TASK_BODY_ID).title("Task").ownerIds(taskOwnerIds).build()));
    }

    private TourDetail tour(ExecutionStatus status) {
        return TourDetail.builder().id(TOUR_ID).stageId(1L).title("Tour").executionStatus(status).build();
    }
}
