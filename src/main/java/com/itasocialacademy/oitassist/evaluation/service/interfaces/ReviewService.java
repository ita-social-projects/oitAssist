package com.itasocialacademy.oitassist.evaluation.service.interfaces;

import com.itasocialacademy.oitassist.evaluation.api.dto.CriterionMark;
import com.itasocialacademy.oitassist.evaluation.api.dto.EvaluationResponse;
import com.itasocialacademy.oitassist.evaluation.api.dto.TaskReviewResponse;
import java.util.List;

public interface ReviewService {
    /**
     * Saves the marks of a submission and calculates its score as the sum of weight
     * times mark over all criteria of the task assignment.
     */
    EvaluationResponse evaluate(Long submissionId, List<CriterionMark> marks, String comment);

    TaskReviewResponse getTaskForReview(Long taskAssignmentId);
}