package com.itasocialacademy.oitassist.taskassignment.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * A group of evaluation criteria of a task assignment, with criteria ordered by
 * position.
 */
@Schema(description = "Group of evaluation criteria")
public record CriterionGroupDetailDTO(
    @Schema(example = "1") Long id,
    @Schema(example = "Form Lego") String title,
    @Schema(example = "0") Integer position,
    List<CriterionDetailDTO> criteria) {
}
