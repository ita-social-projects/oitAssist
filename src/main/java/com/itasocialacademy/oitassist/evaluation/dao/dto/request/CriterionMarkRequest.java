package com.itasocialacademy.oitassist.evaluation.dao.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Mark for one evaluation criterion")
public record CriterionMarkRequest(
    @Schema(description = "Id of the criterion", example = "1") @NotNull Long criterionId,
    @Schema(description = "Mark from 0 to 1",
        example = "0.5") @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double mark) {
}
