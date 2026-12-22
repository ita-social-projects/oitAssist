package com.itasocialacademy.oitassist.evaluation.dao.repository;

import com.itasocialacademy.oitassist.evaluation.dao.model.EvaluationCriterionScore;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluationCriterionScoreRepository extends JpaRepository<EvaluationCriterionScore, Long> {
    List<EvaluationCriterionScore> findAllByEvaluationId(Long evaluationId);

    List<EvaluationCriterionScore> findAllByEvaluationIdIn(Collection<Long> evaluationIds);
}
