package com.itasocialacademy.oitassist.taskassignment.controller;

import com.itasocialacademy.oitassist.core.web.ErrorResponse;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.service.interfaces.CriteriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Task Assignment Criteria V1",
    description = "Weighted evaluation criteria of task assignments")
public class CriteriaController {
    private final CriteriaService criteriaService;

    @Operation(summary = "Get criterion groups and criteria of an assignment",
        description = "Returns groups and their criteria ordered by position. Requires ADMIN, ORG or JURY role.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Criteria retrieved successfully",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = CriterionGroupDetailDTO.class)))),
        @ApiResponse(responseCode = "404", description = "Task assignment not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/task-assignments/{assignmentId}/criteria")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG', 'JURY')")
    public ResponseEntity<List<CriterionGroupDetailDTO>> getCriteria(@PathVariable Long assignmentId) {
        return ResponseEntity.ok(criteriaService.getCriteria(assignmentId));
    }

    @Operation(summary = "Create a criterion group",
        description = "Only the task owner or ADMIN, and only while the tour is SCHEDULED.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Group created"),
        @ApiResponse(responseCode = "400", description = "Invalid input or tour already started"),
        @ApiResponse(responseCode = "403", description = "Not the task owner or admin"),
        @ApiResponse(responseCode = "404", description = "Task assignment not found")
    })
    @PostMapping("/task-assignments/{assignmentId}/criterion-groups")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG')")
    public ResponseEntity<CriterionGroupDetailDTO> createGroup(@PathVariable Long assignmentId,
        @Valid @RequestBody CreateCriterionGroupRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(criteriaService.createGroup(assignmentId, request));
    }

    @Operation(summary = "Update a criterion group",
        description = "Only the task owner or ADMIN, and only while the tour is SCHEDULED.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Group updated"),
        @ApiResponse(responseCode = "400", description = "Invalid input or tour already started"),
        @ApiResponse(responseCode = "403", description = "Not the task owner or admin"),
        @ApiResponse(responseCode = "404", description = "Group not found")
    })
    @PutMapping("/criterion-groups/{groupId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG')")
    public ResponseEntity<CriterionGroupDetailDTO> updateGroup(@PathVariable Long groupId,
        @Valid @RequestBody UpdateCriterionGroupRequestDTO request) {
        return ResponseEntity.ok(criteriaService.updateGroup(groupId, request));
    }

    @Operation(summary = "Delete a criterion group with all its criteria",
        description = "Only the task owner or ADMIN, and only while the tour is SCHEDULED.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Group deleted"),
        @ApiResponse(responseCode = "400", description = "Tour already started"),
        @ApiResponse(responseCode = "403", description = "Not the task owner or admin"),
        @ApiResponse(responseCode = "404", description = "Group not found")
    })
    @DeleteMapping("/criterion-groups/{groupId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG')")
    public ResponseEntity<Void> deleteGroup(@PathVariable Long groupId) {
        criteriaService.deleteGroup(groupId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Create a criterion",
        description = "Only the task owner or ADMIN, and only while the tour is SCHEDULED. "
            + "The maximum points of the assignment are recalculated.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Criterion created"),
        @ApiResponse(responseCode = "400", description = "Invalid input (negative weight, missing group) "
            + "or tour already started"),
        @ApiResponse(responseCode = "403", description = "Not the task owner or admin"),
        @ApiResponse(responseCode = "404", description = "Group not found")
    })
    @PostMapping("/task-criteria")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG')")
    public ResponseEntity<CriterionDetailDTO> createCriterion(
        @Valid @RequestBody CreateCriterionRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(criteriaService.createCriterion(request));
    }

    @Operation(summary = "Update a criterion",
        description = "Only the task owner or ADMIN, and only while the tour is SCHEDULED. "
            + "The maximum points of the assignment are recalculated.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Criterion updated"),
        @ApiResponse(responseCode = "400", description = "Invalid input or tour already started"),
        @ApiResponse(responseCode = "403", description = "Not the task owner or admin"),
        @ApiResponse(responseCode = "404", description = "Criterion not found")
    })
    @PutMapping("/task-criteria/{criterionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG')")
    public ResponseEntity<CriterionDetailDTO> updateCriterion(@PathVariable Long criterionId,
        @Valid @RequestBody UpdateCriterionRequestDTO request) {
        return ResponseEntity.ok(criteriaService.updateCriterion(criterionId, request));
    }

    @Operation(summary = "Delete a criterion",
        description = "Only the task owner or ADMIN, and only while the tour is SCHEDULED. "
            + "The maximum points of the assignment are recalculated.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Criterion deleted"),
        @ApiResponse(responseCode = "400", description = "Tour already started"),
        @ApiResponse(responseCode = "403", description = "Not the task owner or admin"),
        @ApiResponse(responseCode = "404", description = "Criterion not found")
    })
    @DeleteMapping("/task-criteria/{criterionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORG')")
    public ResponseEntity<Void> deleteCriterion(@PathVariable Long criterionId) {
        criteriaService.deleteCriterion(criterionId);
        return ResponseEntity.noContent().build();
    }
}
