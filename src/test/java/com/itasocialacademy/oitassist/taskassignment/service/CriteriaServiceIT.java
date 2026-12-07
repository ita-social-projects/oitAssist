package com.itasocialacademy.oitassist.taskassignment.service;

import com.itasocialacademy.oitassist.PostgresIntegrationTest;
import com.itasocialacademy.oitassist.competition.api.CompetitionFacade;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.ExecutionStatus;
import com.itasocialacademy.oitassist.security.api.interfaces.SecurityFacade;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.dao.repository.TaskAssignmentRepository;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.service.interfaces.CriteriaService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

class CriteriaServiceIT extends PostgresIntegrationTest {
    private static final Long TOUR_ID = 1L;

    @Autowired
    private CriteriaService criteriaService;
    @Autowired
    private TaskAssignmentRepository taskAssignmentRepository;
    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private SecurityFacade securityFacade;
    @MockitoBean
    private CompetitionFacade competitionFacade;

    private Long taskBodyId;
    private Long assignmentId;

    @BeforeEach
    void setUp() {
        when(securityFacade.hasRole("ADMIN")).thenReturn(true);
        when(competitionFacade.findTourById(TOUR_ID)).thenReturn(Optional.of(
            TourDetail.builder().id(TOUR_ID).stageId(1L).title("Tour").executionStatus(ExecutionStatus.SCHEDULED)
                .build()));

        taskBodyId = jdbc.queryForObject(
            "INSERT INTO task_bodies (title, created_by) VALUES ('Task', 1) RETURNING id", Long.class);
        assignmentId = jdbc.queryForObject(
            "INSERT INTO task_assignments (task_body_id, tour_id, requirements, created_by) "
                + "VALUES (?, ?, '{\"requiredFiles\": []}'::jsonb, 1) RETURNING id",
            Long.class, taskBodyId, TOUR_ID);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM task_assignments");
        jdbc.update("DELETE FROM task_bodies");
    }

    @Test
    void newAssignment_shouldStartWithZeroMaxPoints() {
        assertEquals(0.0, maxPoints());
    }

    @Test
    void maxPoints_shouldEqualSumOfAllWeightsAfterEveryChange() {
        CriterionGroupDetailDTO lego =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("Form Lego", null));
        CriterionGroupDetailDTO search =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("Form Search", null));

        CriterionDetailDTO shape = criteriaService.createCriterion(
            new CreateCriterionRequestDTO(lego.id(), "Shape", "Correct shape", 2.5, null));
        assertEquals(2.5, maxPoints());

        criteriaService.createCriterion(new CreateCriterionRequestDTO(lego.id(), "Colour", null, 7.5, null));
        criteriaService.createCriterion(new CreateCriterionRequestDTO(search.id(), "Speed", null, 10.0, null));
        assertEquals(20.0, maxPoints());

        criteriaService.updateCriterion(shape.id(), new UpdateCriterionRequestDTO("Shape", null, 0.0, null));
        assertEquals(17.5, maxPoints(), "Weight 0 keeps the criterion but adds nothing");

        criteriaService.deleteCriterion(shape.id());
        assertEquals(17.5, maxPoints());

        criteriaService.deleteGroup(search.id());
        assertEquals(7.5, maxPoints());
    }

    @Test
    void getCriteria_shouldReturnGroupsAndCriteriaInPositionOrder() {
        CriterionGroupDetailDTO second =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("Second", 1));
        CriterionGroupDetailDTO first =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("First", 0));
        criteriaService.createCriterion(new CreateCriterionRequestDTO(first.id(), "B", null, 1.0, 1));
        criteriaService.createCriterion(new CreateCriterionRequestDTO(first.id(), "A", null, 1.0, 0));
        criteriaService.createCriterion(new CreateCriterionRequestDTO(second.id(), "C", null, 1.0, null));

        List<CriterionGroupDetailDTO> result = criteriaService.getCriteria(assignmentId);

        assertEquals(List.of("First", "Second"), result.stream().map(CriterionGroupDetailDTO::title).toList());
        assertEquals(List.of("A", "B"),
            result.getFirst().criteria().stream().map(CriterionDetailDTO::title).toList());
    }

    @Test
    void deletingAssignment_shouldRemoveItsGroupsAndCriteria() {
        CriterionGroupDetailDTO group =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("Group", null));
        criteriaService.createCriterion(new CreateCriterionRequestDTO(group.id(), "Shape", null, 1.0, null));

        jdbc.update("DELETE FROM task_assignments WHERE id = ?", assignmentId);

        assertEquals(0, count("task_criterion_groups"));
        assertEquals(0, count("task_criteria"));
    }

    @Test
    void database_shouldRejectNegativeWeight() {
        CriterionGroupDetailDTO group =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("Group", null));

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
            "INSERT INTO task_criteria (group_id, title, weight, position) VALUES (?, 'X', -1, 0)", group.id()));
    }

    @Test
    void database_shouldRestrictMarkToZeroOneRange() {
        CriterionGroupDetailDTO group =
            criteriaService.createGroup(assignmentId, new CreateCriterionGroupRequestDTO("Group", null));
        CriterionDetailDTO criterion =
            criteriaService.createCriterion(new CreateCriterionRequestDTO(group.id(), "Shape", null, 1.0, null));
        Long evaluationId = jdbc.queryForObject(
            "INSERT INTO evaluations (score, submission_id) VALUES (1, NULL) RETURNING id", Long.class);

        assertDoesNotThrow(() -> jdbc.update(
            "INSERT INTO evaluation_criterion_scores (evaluation_id, criterion_id, mark) VALUES (?, ?, 1)",
            evaluationId, criterion.id()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
            "INSERT INTO evaluation_criterion_scores (evaluation_id, criterion_id, mark) VALUES (?, ?, 1.5)",
            evaluationId, criterion.id()));

        jdbc.update("DELETE FROM evaluations WHERE id = ?", evaluationId);
    }

    private double maxPoints() {
        return taskAssignmentRepository.findById(assignmentId).orElseThrow().getMaxPoints();
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }
}
