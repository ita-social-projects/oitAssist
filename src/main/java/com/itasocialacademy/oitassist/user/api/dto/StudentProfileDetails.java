package com.itasocialacademy.oitassist.user.api.dto;

import org.springframework.modulith.NamedInterface;

/**
 * Cross-module projection of a {@code StudentProfile}, exposed across module
 * boundaries so consuming modules (e.g. {@code participation},
 * {@code competition}) can inspect the student's school ID and grades without
 * depending on internal {@code user} entities.
 */
@NamedInterface("StudentProfileDetails")
public record StudentProfileDetails(
    Long userId,
    Long schoolId,
    Integer actualGrade,
    Integer participatingGrade,
    String teacherName) {
}
