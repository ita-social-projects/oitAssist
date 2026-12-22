package com.itasocialacademy.oitassist.evaluation.controller;

import com.itasocialacademy.oitassist.ControllerUnitTest;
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
import com.itasocialacademy.oitassist.evaluation.service.interfaces.ReviewService;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReviewControllerTest extends ControllerUnitTest<ReviewController> {
    @Mock
    private ReviewService reviewService;

    @InjectMocks
    private ReviewController reviewController;

    private TaskReviewResponse mockTaskReview;

    @Override
    protected ReviewController getController() {
        return reviewController;
    }

    @BeforeEach
    void setUp() {
        List<TaskFileLink> taskFiles = List.of(
            new TaskFileLink(1L, "a1b2c3d4.pdf", "/api/v1/files/1", "PROBLEM"),
            new TaskFileLink(2L, "e5f6g7h8.docx", "/api/v1/files/2", "SOLUTION"));

        List<SubmissionForReview> submissions = List.of(
            new SubmissionForReview(100L, 4.5, "ok",
                List.of(new CriterionMark(1L, 0.5), new CriterionMark(2L, 1.0)),
                List.of(new FileLink(10L, "deadbeef.pptx", "/api/v1/files/10"))),
            new SubmissionForReview(101L, null, null, List.of(),
                List.of(new FileLink(11L, "cafebabe.pptx", "/api/v1/files/11"))));

        List<CriterionGroupDetailDTO> criteriaGroups = List.of(
            new CriterionGroupDetailDTO(1L, "Form Lego", 0, List.of(
                new CriterionDetailDTO(1L, "Shape", "Correct shape", 5.0, 0),
                new CriterionDetailDTO(2L, "Colour", null, 20.0, 1))));

        mockTaskReview = new TaskReviewResponse(
            10L, "PowerPoint Різдвяна зірка", 25.0, criteriaGroups, taskFiles, submissions);
    }

    // PUT /api/v1/review/submissions/{submissionId}/evaluation — evaluate

    @Test
    void evaluate_validRequest_shouldReturn200() throws Exception {
        List<CriterionMark> marks = List.of(new CriterionMark(1L, 0.5), new CriterionMark(2L, 1.0));
        when(reviewService.evaluate(100L, marks, "good work"))
            .thenReturn(new EvaluationResponse(100L, 22.5, "good work", marks));

        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(marks, "good work")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.submissionId").value(100L))
            .andExpect(jsonPath("$.score").value(22.5))
            .andExpect(jsonPath("$.comment").value("good work"))
            .andExpect(jsonPath("$.marks.length()").value(2));
    }

    @Test
    void evaluate_clientSentTotalScore_shouldBeIgnored() throws Exception {
        List<CriterionMark> marks = List.of(new CriterionMark(1L, 1.0));
        when(reviewService.evaluate(eq(100L), eq(marks), isNull()))
            .thenReturn(new EvaluationResponse(100L, 5.0, null, marks));

        Map<String, Object> body = new HashMap<>();
        body.put("marks", List.of(Map.of("criterionId", 1L, "mark", 1.0)));
        body.put("score", 999.0);

        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.score").value(5.0));
    }

    @Test
    void evaluate_markAboveOne_shouldReturn400() throws Exception {
        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(List.of(new CriterionMark(1L, 1.5)), null)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void evaluate_negativeMark_shouldReturn400() throws Exception {
        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(List.of(new CriterionMark(1L, -0.1)), null)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void evaluate_nullMark_shouldReturn400() throws Exception {
        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(List.of(new CriterionMark(1L, null)), null)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void evaluate_missingCriterionId_shouldReturn400() throws Exception {
        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(List.of(new CriterionMark(null, 0.5)), null)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void evaluate_missingMarks_shouldReturn400() throws Exception {
        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"comment\": \"no marks\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(reviewService);
    }

    @Test
    void evaluate_serviceRejectsMarks_shouldReturn400() throws Exception {
        List<CriterionMark> marks = List.of(new CriterionMark(77L, 0.5));
        when(reviewService.evaluate(eq(100L), eq(marks), isNull()))
            .thenThrow(new ValidationException(
                "Unknown criterion: 77", ErrorCode.COMMON_VALIDATION_FAILED));

        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(marks, null)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void evaluate_tourNotInEvaluationPhase_shouldReturn400() throws Exception {
        List<CriterionMark> marks = List.of(new CriterionMark(1L, 0.5));
        when(reviewService.evaluate(eq(100L), eq(marks), isNull()))
            .thenThrow(new ValidationException(
                "Score can be set or changed only while the tour is in evaluation phase",
                ErrorCode.COMMON_VALIDATION_FAILED));

        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(marks, null)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void evaluate_tourNotFound_shouldReturn404() throws Exception {
        List<CriterionMark> marks = List.of(new CriterionMark(1L, 0.5));
        when(reviewService.evaluate(eq(100L), eq(marks), isNull()))
            .thenThrow(new TourNotFoundException(1L));

        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(marks, null)))
            .andExpect(status().isNotFound());
    }

    @Test
    void evaluate_notAuthenticated_shouldReturn403() throws Exception {
        List<CriterionMark> marks = List.of(new CriterionMark(1L, 0.5));
        when(reviewService.evaluate(eq(100L), eq(marks), isNull()))
            .thenThrow(new AuthorizationException("Not authenticated", ErrorCode.ACCESS_DENIED));

        mockMvc.perform(put("/api/v1/review/submissions/{submissionId}/evaluation", 100L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(evaluateRequestJson(marks, null)))
            .andExpect(status().isForbidden());
    }

    // GET /api/v1/review/tasks/{taskAssignmentId} — getTaskForReview

    @Test
    void getTaskForReview_existingAssignment_shouldReturn200() throws Exception {
        when(reviewService.getTaskForReview(10L)).thenReturn(mockTaskReview);

        mockMvc.perform(get("/api/v1/review/tasks/{taskAssignmentId}", 10L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.taskAssignmentId").value(10L))
            .andExpect(jsonPath("$.taskTitle").value("PowerPoint Різдвяна зірка"))
            .andExpect(jsonPath("$.maxPoints").value(25.0))
            .andExpect(jsonPath("$.criteriaGroups[0].title").value("Form Lego"))
            .andExpect(jsonPath("$.criteriaGroups[0].criteria[0].weight").value(5.0))
            .andExpect(jsonPath("$.criteriaGroups[0].criteria[1].title").value("Colour"))
            .andExpect(jsonPath("$.submissions[0].marks.length()").value(2))
            .andExpect(jsonPath("$.taskFiles").isArray())
            .andExpect(jsonPath("$.taskFiles[0].role").value("PROBLEM"))
            .andExpect(jsonPath("$.submissions").isArray())
            .andExpect(jsonPath("$.submissions.length()").value(2));
    }

    @Test
    void getTaskForReview_shouldNotExposeParticipantFilenames() throws Exception {
        when(reviewService.getTaskForReview(10L)).thenReturn(mockTaskReview);

        mockMvc.perform(get("/api/v1/review/tasks/{taskAssignmentId}", 10L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.submissions[0].files[0].storedFilename").value("deadbeef.pptx"))
            .andExpect(jsonPath("$.submissions[0].files[0].originalFilename").doesNotExist());
    }

    @Test
    void getTaskForReview_notEvaluatedSubmission_shouldReturnNullScore() throws Exception {
        when(reviewService.getTaskForReview(10L)).thenReturn(mockTaskReview);

        mockMvc.perform(get("/api/v1/review/tasks/{taskAssignmentId}", 10L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.submissions[0].score").value(4.5))
            .andExpect(jsonPath("$.submissions[1].score").doesNotExist());
    }

    @Test
    void getTaskForReview_assignmentNotFound_shouldReturn404() throws Exception {
        when(reviewService.getTaskForReview(99L))
            .thenThrow(new ValidationException(
                "Task assignment not found: 99", ErrorCode.TASK_ASSIGNMENT_NOT_FOUND));

        mockMvc.perform(get("/api/v1/review/tasks/{taskAssignmentId}", 99L))
            .andExpect(status().isNotFound());
    }

    @Test
    void getTaskForReview_notAuthenticated_shouldReturn403() throws Exception {
        when(reviewService.getTaskForReview(10L))
            .thenThrow(new AuthorizationException("Not authenticated", ErrorCode.ACCESS_DENIED));

        mockMvc.perform(get("/api/v1/review/tasks/{taskAssignmentId}", 10L))
            .andExpect(status().isForbidden());
    }

    private String evaluateRequestJson(List<CriterionMark> marks, String comment) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("marks", marks);
        body.put("comment", comment);
        return objectMapper.writeValueAsString(body);
    }
}
