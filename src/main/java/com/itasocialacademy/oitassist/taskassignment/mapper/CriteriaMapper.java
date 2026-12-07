package com.itasocialacademy.oitassist.taskassignment.mapper;

import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.api.dto.CriterionGroupDetailDTO;
import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskCriterion;
import com.itasocialacademy.oitassist.taskassignment.dao.model.TaskCriterionGroup;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CriteriaMapper {
    CriterionDetailDTO toDetail(TaskCriterion criterion);

    CriterionGroupDetailDTO toDetail(TaskCriterionGroup group);
}
