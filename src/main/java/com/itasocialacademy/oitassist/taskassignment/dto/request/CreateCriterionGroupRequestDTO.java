package com.itasocialacademy.oitassist.taskassignment.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@Schema(description = "DTO for creating a criterion group")
public record CreateCriterionGroupRequestDTO(
    @Schema(description = "Group title", example = "Form Lego",
        requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank @Size(max = 255) String title,

    @Schema(description = "Position among groups; appended to the end when omitted", example = "0",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer position) {
}
