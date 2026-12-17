package com.itasocialacademy.oitassist.participation.dao.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Builder
@Schema(description = "Student academic summary information of student")
public record StudentAcademicSummary(
    Long schoolId,
    String schoolName,
    String schoolShortName,
    String settlement,
    String districtCode,
    String districtName,
    String regionName,
    Integer actualGrade,
    Integer participatingGrade,
    String teacherName) {
}
