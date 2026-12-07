package com.itasocialacademy.oitassist.evaluation.dao.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Schema(description = "Jury evaluation of a submission; the total score is calculated by the server")
public record EvaluateSubmissionRequest(
    @Schema(description = "One mark for every criterion") @NotNull @Valid List<CriterionMarkRequest> marks,
    String comment) {
}
