package com.itasocialacademy.oitassist.evaluation.api.dto;

import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import java.util.List;

/**
 * Everything the jury needs to review one task assignment: the evaluation
 * criteria, the reference solution files and the anonymized submissions.
 */
public record TaskReviewResponse(
    Long taskAssignmentId,
    String taskTitle,
    Double maxPoints,
    List<CriterionGroupDetailDTO> criteriaGroups,
    List<TaskFileLink> taskFiles,
    List<SubmissionForReview> submissions) {
}
