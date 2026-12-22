package com.itasocialacademy.oitassist.taskassignment.controller;

import com.itasocialacademy.oitassist.ControllerUnitTest;
import com.itasocialacademy.oitassist.competition.exceptions.CompetitionHierarchyValidationException;
import com.itasocialacademy.oitassist.core.enums.ErrorCode;
import com.itasocialacademy.oitassist.core.exceptions.AuthorizationException;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.exceptions.TaskAssignmentNotFoundException;
import com.itasocialacademy.oitassist.taskassignment.service.interfaces.CriteriaService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.http.MediaType;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CriteriaControllerTest extends ControllerUnitTest<CriteriaController> {
    @Mock
    private CriteriaService criteriaService;

    @InjectMocks
    private CriteriaController criteriaController;

    @Override
    protected CriteriaController getController() {
        return criteriaController;
    }

    private static final CriterionDetailDTO CRITERION = new CriterionDetailDTO(7L, "Shape", "Correct", 2.5, 0);
    private static final CriterionGroupDetailDTO GROUP =
        new CriterionGroupDetailDTO(5L, "Form Lego", 0, List.of(CRITERION));

    // GET /task-assignments/{id}/criteria

    @Test
    void getCriteria_shouldReturnGroupsWithCriteria() throws Exception {
        when(criteriaService.getCriteria(1L)).thenReturn(List.of(GROUP));

        mockMvc.perform(get("/api/v1/task-assignments/{id}/criteria", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Form Lego"))
            .andExpect(jsonPath("$[0].criteria[0].title").value("Shape"))
            .andExpect(jsonPath("$[0].criteria[0].condition").value("Correct"))
            .andExpect(jsonPath("$[0].criteria[0].weight").value(2.5));
    }

    @Test
    void getCriteria_unknownAssignment_shouldReturn404() throws Exception {
        when(criteriaService.getCriteria(99L)).thenThrow(new TaskAssignmentNotFoundException(99L));

        mockMvc.perform(get("/api/v1/task-assignments/{id}/criteria", 99L))
            .andExpect(status().isNotFound());
    }

    // POST /task-assignments/{id}/criterion-groups

    @Test
    void createGroup_validRequest_shouldReturn201() throws Exception {
        when(criteriaService.createGroup(eq(1L), any())).thenReturn(GROUP);

        mockMvc.perform(post("/api/v1/task-assignments/{id}/criterion-groups", 1L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(Map.of("title", "Form Lego"))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(5L));
    }

    @Test
    void createGroup_blankTitle_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/v1/task-assignments/{id}/criterion-groups", 1L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(Map.of("title", " "))))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void createGroup_notOwner_shouldReturn403() throws Exception {
        when(criteriaService.createGroup(eq(1L), any()))
            .thenThrow(new AuthorizationException("denied", ErrorCode.ACCESS_DENIED));

        mockMvc.perform(post("/api/v1/task-assignments/{id}/criterion-groups", 1L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(Map.of("title", "Form Lego"))))
            .andExpect(status().isForbidden());
    }

    @Test
    void createGroup_tourStarted_shouldReturn400() throws Exception {
        when(criteriaService.createGroup(eq(1L), any()))
            .thenThrow(new CompetitionHierarchyValidationException("Tour has already started"));

        mockMvc.perform(post("/api/v1/task-assignments/{id}/criterion-groups", 1L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(Map.of("title", "Form Lego"))))
            .andExpect(status().isBadRequest());
    }

    // PUT / DELETE /criterion-groups/{id}

    @Test
    void updateGroup_validRequest_shouldReturn200() throws Exception {
        when(criteriaService.updateGroup(eq(5L), any())).thenReturn(GROUP);

        mockMvc.perform(put("/api/v1/criterion-groups/{id}", 5L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(Map.of("title", "Form Lego", "position", 1))))
            .andExpect(status().isOk());
    }

    @Test
    void updateGroup_negativePosition_shouldReturn400() throws Exception {
        mockMvc.perform(put("/api/v1/criterion-groups/{id}", 5L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(Map.of("title", "Form Lego", "position", -1))))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void deleteGroup_shouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/v1/criterion-groups/{id}", 5L))
            .andExpect(status().isNoContent());

        verify(criteriaService).deleteGroup(5L);
    }

    @Test
    void deleteGroup_notOwner_shouldReturn403() throws Exception {
        doThrow(new AuthorizationException("denied", ErrorCode.ACCESS_DENIED))
            .when(criteriaService).deleteGroup(5L);

        mockMvc.perform(delete("/api/v1/criterion-groups/{id}", 5L))
            .andExpect(status().isForbidden());
    }

    // POST /task-criteria

    @Test
    void createCriterion_validRequest_shouldReturn201() throws Exception {
        when(criteriaService.createCriterion(any())).thenReturn(CRITERION);

        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "Shape", 2.5)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.weight").value(2.5));
    }

    @Test
    void createCriterion_zeroWeight_shouldReturn201() throws Exception {
        when(criteriaService.createCriterion(any())).thenReturn(CRITERION);

        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "Ignored", 0.0)))
            .andExpect(status().isCreated());
    }

    @Test
    void createCriterion_negativeWeight_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "Shape", -0.5)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void createCriterion_missingWeight_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "Shape", null)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void createCriterion_missingGroup_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(null, "Shape", 1.0)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void createCriterion_blankTitle_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "", 1.0)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void createCriterion_notOwner_shouldReturn403() throws Exception {
        when(criteriaService.createCriterion(any()))
            .thenThrow(new AuthorizationException("denied", ErrorCode.ACCESS_DENIED));

        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "Shape", 1.0)))
            .andExpect(status().isForbidden());
    }

    @Test
    void createCriterion_tourStarted_shouldReturn400() throws Exception {
        when(criteriaService.createCriterion(any()))
            .thenThrow(new CompetitionHierarchyValidationException("Tour has already started"));

        mockMvc.perform(post("/api/v1/task-criteria")
            .contentType(MediaType.APPLICATION_JSON)
            .content(criterionJson(5L, "Shape", 1.0)))
            .andExpect(status().isBadRequest());
    }

    // PUT / DELETE /task-criteria/{id}

    @Test
    void updateCriterion_validRequest_shouldReturn200() throws Exception {
        when(criteriaService.updateCriterion(eq(7L), any())).thenReturn(CRITERION);

        Map<String, Object> body = new HashMap<>();
        body.put("title", "Shape");
        body.put("weight", 3.0);

        mockMvc.perform(put("/api/v1/task-criteria/{id}", 7L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(body)))
            .andExpect(status().isOk());
    }

    @Test
    void updateCriterion_negativeWeight_shouldReturn400() throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Shape");
        body.put("weight", -1.0);

        mockMvc.perform(put("/api/v1/task-criteria/{id}", 7L)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(body)))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(criteriaService);
    }

    @Test
    void deleteCriterion_shouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/v1/task-criteria/{id}", 7L))
            .andExpect(status().isNoContent());

        verify(criteriaService).deleteCriterion(7L);
    }

    private String criterionJson(Long groupId, String title, Double weight) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("groupId", groupId);
        body.put("title", title);
        body.put("weight", weight);
        return json(body);
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }
}
