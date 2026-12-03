package com.itasocialacademy.oitassist.user.dao.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@ToString
@Schema(description = "Request DTO for creating or updating a student profile")
public class StudentProfileRequestDTO {
    @NotNull(message = "School is required")
    @Schema(description = "ID of the student's school", example = "1")
    private Long schoolId;

    @NotNull(message = "Actual grade is required")
    @Min(value = 1, message = "Actual grade must be between 1 and 11")
    @Max(value = 11, message = "Actual grade must be between 1 and 11")
    @Schema(description = "Student's actual school grade (1-11)", example = "9")
    private Integer actualGrade;

    @NotNull(message = "Participating grade is required")
    @Min(value = 1, message = "Participating grade must be between 1 and 11")
    @Max(value = 11, message = "Participating grade must be between 1 and 11")
    @Schema(description = "Grade category the student competes in (1-11, >= actualGrade)", example = "10")
    private Integer participatingGrade;

    @Size(max = 255, message = "Teacher name must be at most 255 characters")
    @Schema(description = "Full name of the supervising teacher (optional)", example = "Іваненко Олена Петрівна")
    private String teacherName;
}
