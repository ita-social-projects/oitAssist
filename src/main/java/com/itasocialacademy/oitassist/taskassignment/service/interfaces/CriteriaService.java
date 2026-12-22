package com.itasocialacademy.oitassist.taskassignment.service.interfaces;

import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.CreateCriterionRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionGroupRequestDTO;
import com.itasocialacademy.oitassist.taskassignment.dto.request.UpdateCriterionRequestDTO;
import java.util.List;

/**
 * Manages criterion groups and weighted criteria of task assignments. Every
 * change recalculates the maximum points of the assignment as the sum of all
 * weights.
 */
public interface CriteriaService {
    List<CriterionGroupDetailDTO> getCriteria(Long taskAssignmentId);

    CriterionGroupDetailDTO createGroup(Long taskAssignmentId, CreateCriterionGroupRequestDTO request);

    CriterionGroupDetailDTO updateGroup(Long groupId, UpdateCriterionGroupRequestDTO request);

    void deleteGroup(Long groupId);

    CriterionDetailDTO createCriterion(CreateCriterionRequestDTO request);

    CriterionDetailDTO updateCriterion(Long criterionId, UpdateCriterionRequestDTO request);

    void deleteCriterion(Long criterionId);
}
