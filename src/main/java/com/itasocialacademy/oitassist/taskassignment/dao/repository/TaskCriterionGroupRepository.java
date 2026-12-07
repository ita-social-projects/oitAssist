package com.itasocialacademy.oitassist.taskassignment.dao.repository;

import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskCriterionGroup;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskCriterionGroupRepository extends JpaRepository<TaskCriterionGroup, Long> {
    List<TaskCriterionGroup> findAllByTaskAssignmentIdOrderByPositionAscIdAsc(Long taskAssignmentId);

    @Query("SELECT COALESCE(MAX(g.position), -1) FROM TaskCriterionGroup g WHERE g.taskAssignmentId = :assignmentId")
    int findMaxPosition(Long assignmentId);

    @Query("SELECT COALESCE(SUM(c.weight), 0.0) FROM TaskCriterion c WHERE c.group.taskAssignmentId = :assignmentId")
    double sumWeightsByAssignmentId(Long assignmentId);

    @Query("SELECT c.group FROM TaskCriterion c WHERE c.id = :criterionId")
    Optional<TaskCriterionGroup> findByCriterionId(Long criterionId);
}
