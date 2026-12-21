package com.itasocialacademy.oitassist.participation.mapper.interfaces;

import com.itasocialacademy.oitassist.participation.dao.dto.response.StudentAcademicSummary;
import com.itasocialacademy.oitassist.participation.dao.dto.response.UserSummary;
import com.itasocialacademy.oitassist.school.api.dto.SchoolDetail;
import com.itasocialacademy.oitassist.user.api.dto.StudentProfileDetails;
import com.itasocialacademy.oitassist.user.api.dto.UserProfileDetails;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.WARN)
public interface UserSummaryMapper {
    UserSummary toUserSummary(UserProfileDetails userProfile);

    @Mapping(target = "schoolName", source = "school.name")
    @Mapping(target = "schoolShortName", source = "school.shortName")
    StudentAcademicSummary toStudentAcademicSummary(StudentProfileDetails profile, SchoolDetail school);
}
