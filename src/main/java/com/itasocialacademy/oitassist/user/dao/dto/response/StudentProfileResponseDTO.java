package com.itasocialacademy.oitassist.user.dao.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Response DTO representing a student profile")
public class StudentProfileResponseDTO {
    @Schema(description = "ID of the student's school", example = "1")
    private Long schoolId;

    @Schema(description = "Full name of the student's school", example = "Ліцей №1")
    private String schoolName;

    @Schema(description = "KATOTTG code of the region", example = "UA74")
    private String regionCode;

    @Schema(description = "Name of the region", example = "Чернігівська область")
    private String regionName;

    @Schema(description = "KATOTTG code of the district", example = "UA7406")
    private String districtCode;

    @Schema(description = "Name of the district", example = "Новгород-Сіверський район")
    private String districtName;

    @Schema(description = "Name of the settlement (city/village)", example = "м. Новгород-Сіверський")
    private String settlement;

    @Schema(description = "Student's actual school grade (1-11)", example = "9")
    private Integer actualGrade;

    @Schema(description = "Grade category the student competes in (1-11)", example = "10")
    private Integer participatingGrade;

    @Schema(description = "Full name of the supervising teacher", example = "Іваненко Олена Петрівна")
    private String teacherName;

    @JsonProperty("isCompleted")
    @Schema(name = "isCompleted", description = "Whether the student profile has been filled out", example = "true")
    private boolean completed;
}
