package com.itasocialacademy.oitassist.taskassignment.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@Schema(description = "DTO for updating a criterion")
public record UpdateCriterionRequestDTO(
    @Schema(description = "Criterion title", example = "Correct shape",
        requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank @Size(max = 255) String title,

    @Schema(description = "Condition under which the full mark is given",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED) String condition,

    @Schema(description = "Weight, must not be negative; 0 means the criterion is ignored", example = "2.5",
        requiredMode = Schema.RequiredMode.REQUIRED) @NotNull @DecimalMin("0.0") Double weight,

    @Schema(description = "Position within the group; unchanged when omitted", example = "0",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer position) {
}
