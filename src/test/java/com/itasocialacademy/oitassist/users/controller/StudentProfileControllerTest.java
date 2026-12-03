package com.itasocialacademy.oitassist.users.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.itasocialacademy.oitassist.ControllerUnitTest;
import com.itasocialacademy.oitassist.core.enums.ErrorCode;
import com.itasocialacademy.oitassist.core.exceptions.NotFoundException;
import com.itasocialacademy.oitassist.user.controller.StudentProfileController;
import com.itasocialacademy.oitassist.user.dao.dto.request.StudentProfileRequestDTO;
import com.itasocialacademy.oitassist.user.dao.dto.response.StudentProfileResponseDTO;
import com.itasocialacademy.oitassist.user.exceptions.InvalidGradeException;
import com.itasocialacademy.oitassist.user.service.interfaces.StudentProfileService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.http.MediaType;

@DisplayName("Unit tests for StudentProfileController")
class StudentProfileControllerTest extends ControllerUnitTest<StudentProfileController> {
    @Mock
    private StudentProfileService studentProfileService;

    @InjectMocks
    private StudentProfileController studentProfileController;

    @Override
    protected StudentProfileController getController() {
        return studentProfileController;
    }

    @Test
    @DisplayName("GET /profile/student should return 200 with completed student profile")
    void getProfile_ShouldReturnOkWithCompletedProfile_WhenProfileExists() throws Exception {
        StudentProfileResponseDTO response = buildCompletedResponse();
        when(studentProfileService.getCurrentStudentProfile()).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/profile/student").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.schoolId").value(8L))
            .andExpect(jsonPath("$.schoolName").value("Гімназія № 87 міста Києва"))
            .andExpect(jsonPath("$.regionCode").value("UA80"))
            .andExpect(jsonPath("$.regionName").value("місто Київ"))
            .andExpect(jsonPath("$.districtCode").value("UA8000"))
            .andExpect(jsonPath("$.districtName").value("місто Київ"))
            .andExpect(jsonPath("$.settlement").value("Київ"))
            .andExpect(jsonPath("$.actualGrade").value(9))
            .andExpect(jsonPath("$.participatingGrade").value(10))
            .andExpect(jsonPath("$.teacherName").value("Іваненко Олена Петрівна"))
            .andExpect(jsonPath("$.isCompleted").value(true));

        verify(studentProfileService).getCurrentStudentProfile();
    }

    @Test
    @DisplayName("GET /profile/student should return 200 with isCompleted=false when profile is not filled")
    void getProfile_ShouldReturnOkWithIncompleteProfile_WhenProfileNotFilled() throws Exception {
        StudentProfileResponseDTO response = StudentProfileResponseDTO.builder()
            .completed(false)
            .build();
        when(studentProfileService.getCurrentStudentProfile()).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/profile/student").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.schoolId").doesNotExist())
            .andExpect(jsonPath("$.isCompleted").value(false));

        verify(studentProfileService).getCurrentStudentProfile();
    }

    @Test
    @DisplayName("PUT /profile/student should return 200 with saved profile when request is valid")
    void updateProfile_ShouldReturnOk_WhenRequestIsValid() throws Exception {
        StudentProfileRequestDTO request = StudentProfileRequestDTO.builder()
            .schoolId(8L)
            .actualGrade(9)
            .participatingGrade(10)
            .teacherName("Іваненко Олена Петрівна")
            .build();
        StudentProfileResponseDTO response = buildCompletedResponse();

        when(studentProfileService.updateCurrentStudentProfile(request)).thenReturn(response);

        mockMvc.perform(put("/api/v1/users/profile/student")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.schoolId").value(8L))
            .andExpect(jsonPath("$.actualGrade").value(9))
            .andExpect(jsonPath("$.participatingGrade").value(10))
            .andExpect(jsonPath("$.isCompleted").value(true));

        verify(studentProfileService).updateCurrentStudentProfile(request);
    }

    @Test
    @DisplayName("PUT /profile/student should return 400 when DTO validation fails")
    void updateProfile_ShouldReturnBadRequest_WhenValidationFails() throws Exception {
        StudentProfileRequestDTO invalidRequest = StudentProfileRequestDTO.builder()
            .schoolId(null)
            .actualGrade(0)
            .participatingGrade(12)
            .build();

        mockMvc.perform(put("/api/v1/users/profile/student")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(invalidRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(ErrorCode.COMMON_VALIDATION_FAILED.name()))
            .andExpect(jsonPath("$.details.errors.schoolId").value("School is required"))
            .andExpect(jsonPath("$.details.errors.actualGrade").value("Actual grade must be between 1 and 11"))
            .andExpect(jsonPath("$.details.errors.participatingGrade")
                .value("Participating grade must be between 1 and 11"));

        verifyNoInteractions(studentProfileService);
    }

    @Test
    @DisplayName("PUT /profile/student should return 400 when participating grade is less than actual grade")
    void updateProfile_ShouldReturnBadRequest_WhenInvalidGradeExceptionThrown() throws Exception {
        StudentProfileRequestDTO request = StudentProfileRequestDTO.builder()
            .schoolId(8L)
            .actualGrade(10)
            .participatingGrade(9)
            .build();

        when(studentProfileService.updateCurrentStudentProfile(any(StudentProfileRequestDTO.class)))
            .thenThrow(new InvalidGradeException());

        mockMvc.perform(put("/api/v1/users/profile/student")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(ErrorCode.COMMON_VALIDATION_FAILED.name()))
            .andExpect(jsonPath("$.message").value("Participating grade cannot be less than actual grade"));
    }

    @Test
    @DisplayName("PUT /profile/student should return 404 when school does not exist")
    void updateProfile_ShouldReturnNotFound_WhenSchoolNotFound() throws Exception {
        StudentProfileRequestDTO request = StudentProfileRequestDTO.builder()
            .schoolId(999L)
            .actualGrade(9)
            .participatingGrade(10)
            .build();

        when(studentProfileService.updateCurrentStudentProfile(any(StudentProfileRequestDTO.class)))
            .thenThrow(new NotFoundException("School with id 999 not found", ErrorCode.ENTITY_NOT_FOUND));

        mockMvc.perform(put("/api/v1/users/profile/student")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value(ErrorCode.ENTITY_NOT_FOUND.name()))
            .andExpect(jsonPath("$.message").value("School with id 999 not found"));
    }

    private StudentProfileResponseDTO buildCompletedResponse() {
        return StudentProfileResponseDTO.builder()
            .schoolId(8L)
            .schoolName("Гімназія № 87 міста Києва")
            .regionCode("UA80")
            .regionName("місто Київ")
            .districtCode("UA8000")
            .districtName("місто Київ")
            .settlement("Київ")
            .actualGrade(9)
            .participatingGrade(10)
            .teacherName("Іваненко Олена Петрівна")
            .completed(true)
            .build();
    }
}
