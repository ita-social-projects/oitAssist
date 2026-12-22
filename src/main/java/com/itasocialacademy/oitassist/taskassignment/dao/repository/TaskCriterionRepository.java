package com.itasocialacademy.oitassist.taskassignment.dao.repository;

import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskCriterion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskCriterionRepository extends JpaRepository<TaskCriterion, Long> {
    @Query("SELECT COALESCE(MAX(c.position), -1) FROM TaskCriterion c WHERE c.group.id = :groupId")
    int findMaxPosition(Long groupId);
}
