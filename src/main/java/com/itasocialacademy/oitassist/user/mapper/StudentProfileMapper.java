package com.itasocialacademy.oitassist.user.mapper;

import com.itasocialacademy.oitassist.school.api.dto.SchoolDetail;
import com.itasocialacademy.oitassist.user.api.dto.StudentProfileDetails;
import com.itasocialacademy.oitassist.user.dao.dto.request.StudentProfileRequestDTO;
import com.itasocialacademy.oitassist.user.dao.dto.response.StudentProfileResponseDTO;
import com.itasocialacademy.oitassist.user.dao.model.StudentProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface StudentProfileMapper {
    @Mapping(target = "schoolName", source = "school.name")
    @Mapping(target = "completed", constant = "true")
    StudentProfileResponseDTO toResponseDTO(StudentProfile profile, SchoolDetail school);

    StudentProfileDetails toDetails(StudentProfile entity);

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(StudentProfileRequestDTO request, @MappingTarget StudentProfile entity);
}
