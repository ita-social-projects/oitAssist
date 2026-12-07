package com.itasocialacademy.oitassist.taskassignment.dto.request;

import com.itasocialacademy.oitassist.taskassignment.dao.enums.AssignmentVisibility;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Schema(description = "DTO for updating an existing task assignment")
public record UpdateTaskAssignmentRequestDTO(
    @Schema(
        description = "Visibility of the assignment",
        example = "HIDDEN",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED) AssignmentVisibility visibility,

    @Schema(
        description = "Requirements and constraints for submitted files",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid TaskRequirementsRequestDTO requirements,

    @Schema(description = "Optimistic locking version; must be echoed back on updates",
        requiredMode = Schema.RequiredMode.REQUIRED) @NotNull Long version) {
}
