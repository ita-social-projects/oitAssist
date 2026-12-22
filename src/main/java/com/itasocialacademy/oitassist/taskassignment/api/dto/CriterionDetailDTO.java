package com.itasocialacademy.oitassist.taskassignment.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A weighted evaluation criterion of a task assignment.
 */
@Schema(description = "Weighted evaluation criterion")
public record CriterionDetailDTO(
    @Schema(example = "1") Long id,
    @Schema(example = "Correct shape") String title,
    @Schema(description = "Condition under which the full mark is given") String condition,
    @Schema(description = "Weight of the criterion, 0 means the criterion is ignored", example = "2.5") Double weight,
    @Schema(example = "0") Integer position) {
}
