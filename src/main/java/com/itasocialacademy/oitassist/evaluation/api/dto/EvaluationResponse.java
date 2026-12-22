package com.itasocialacademy.oitassist.evaluation.api.dto;

import java.util.List;

/**
 * Result of a jury evaluation: the submission, its calculated score and marks
 * per criterion.
 */
public record EvaluationResponse(
    Long submissionId,
    Double score,
    String comment,
    List<CriterionMark> marks) {
}
