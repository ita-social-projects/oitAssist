package com.itasocialacademy.oitassist.evaluation.api.dto;

/**
 * Mark from 0 to 1 given for one evaluation criterion.
 */
public record CriterionMark(
    Long criterionId,
    Double mark) {
}
