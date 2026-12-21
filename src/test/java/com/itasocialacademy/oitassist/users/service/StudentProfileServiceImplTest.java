package com.itasocialacademy.oitassist.users.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.itasocialacademy.oitassist.core.enums.ErrorCode;
import com.itasocialacademy.oitassist.core.exceptions.NotFoundException;
import com.itasocialacademy.oitassist.school.api.dto.SchoolDetail;
import com.itasocialacademy.oitassist.school.api.interfaces.SchoolFacade;
import com.itasocialacademy.oitassist.security.api.interfaces.SecurityFacade;
import com.itasocialacademy.oitassist.user.api.dto.StudentProfileDetails;
import com.itasocialacademy.oitassist.user.dao.dto.request.StudentProfileRequestDTO;
import com.itasocialacademy.oitassist.user.dao.dto.response.StudentProfileResponseDTO;
import com.itasocialacademy.oitassist.user.dao.model.StudentProfile;
import com.itasocialacademy.oitassist.user.dao.model.User;
import com.itasocialacademy.oitassist.user.dao.repository.StudentProfileRepository;
import com.itasocialacademy.oitassist.user.dao.repository.UserRepository;
import com.itasocialacademy.oitassist.user.exceptions.InvalidGradeException;
import com.itasocialacademy.oitassist.user.exceptions.UserAuthorizationException;
import com.itasocialacademy.oitassist.user.exceptions.UserNotFoundException;
import com.itasocialacademy.oitassist.user.mapper.StudentProfileMapper;
import com.itasocialacademy.oitassist.user.service.StudentProfileServiceImpl;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit tests for StudentProfileServiceImpl")
class StudentProfileServiceImplTest {
    private static final Long USER_ID = 1L;
    private static final Long SCHOOL_ID = 8L;

    @Mock
    private StudentProfileRepository studentProfileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SchoolFacade schoolFacade;

    @Mock
    private SecurityFacade securityFacade;

    @Mock
    private StudentProfileMapper studentProfileMapper;

    @InjectMocks
    private StudentProfileServiceImpl studentProfileService;

    @Test
    @DisplayName("Should return completed profile DTO when student profile and school exist")
    void getCurrentStudentProfile_ShouldReturnCompletedProfile_WhenProfileExists() {
        StudentProfile profile = buildProfile();
        SchoolDetail school = buildSchoolDetail();
        StudentProfileResponseDTO expectedResponse = buildCompletedResponse();

        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
        when(schoolFacade.findSchoolById(SCHOOL_ID)).thenReturn(Optional.of(school));
        when(studentProfileMapper.toResponseDTO(profile, school)).thenReturn(expectedResponse);

        StudentProfileResponseDTO result = studentProfileService.getCurrentStudentProfile();

        assertThat(result).isEqualTo(expectedResponse);
        assertThat(result.isCompleted()).isTrue();
        verify(schoolFacade).findSchoolById(SCHOOL_ID);
        verify(studentProfileMapper).toResponseDTO(profile, school);
    }

    @Test
    @DisplayName("Should return incomplete profile DTO when student profile does not exist")
    void getCurrentStudentProfile_ShouldReturnIncompleteProfile_WhenProfileDoesNotExist() {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());

        StudentProfileResponseDTO result = studentProfileService.getCurrentStudentProfile();

        assertThat(result.isCompleted()).isFalse();
        assertThat(result.getSchoolId()).isNull();
        assertThat(result.getActualGrade()).isNull();
        verifyNoInteractions(schoolFacade, studentProfileMapper);
    }

    @Test
    @DisplayName("Should throw NotFoundException when profile exists but associated school is not found")
    void getCurrentStudentProfile_ShouldThrowNotFoundException_WhenSchoolNotFound() {
        StudentProfile profile = buildProfile();

        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
        when(schoolFacade.findSchoolById(SCHOOL_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentProfileService.getCurrentStudentProfile())
            .isInstanceOf(NotFoundException.class)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ENTITY_NOT_FOUND);

        verifyNoInteractions(studentProfileMapper);
    }

    @Test
    @DisplayName("Should throw UserAuthorizationException when current user is not authenticated")
    void getCurrentStudentProfile_ShouldThrowUserAuthorizationException_WhenUnauthenticated() {
        when(securityFacade.getCurrentUserId()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentProfileService.getCurrentStudentProfile())
            .isInstanceOf(UserAuthorizationException.class);

        verifyNoInteractions(studentProfileRepository, schoolFacade, studentProfileMapper);
    }

    @Test
    @DisplayName("Should create new student profile when profile does not exist yet")
    void updateCurrentStudentProfile_ShouldCreateProfile_WhenProfileDoesNotExist() {
        StudentProfileRequestDTO request = buildRequest(SCHOOL_ID, 9, 10, "Іваненко Олена Петрівна");
        SchoolDetail school = buildSchoolDetail();
        User user = User.builder().id(USER_ID).build();
        StudentProfile savedProfile = buildProfile();
        StudentProfileResponseDTO expectedResponse = buildCompletedResponse();

        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(schoolFacade.findSchoolById(SCHOOL_ID)).thenReturn(Optional.of(school));
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(studentProfileRepository.save(any(StudentProfile.class))).thenReturn(savedProfile);
        when(studentProfileMapper.toResponseDTO(savedProfile, school)).thenReturn(expectedResponse);

        StudentProfileResponseDTO result = studentProfileService.updateCurrentStudentProfile(request);

        assertThat(result).isEqualTo(expectedResponse);

        ArgumentCaptor<StudentProfile> profileCaptor = ArgumentCaptor.forClass(StudentProfile.class);
        verify(studentProfileRepository).save(profileCaptor.capture());
        assertThat(profileCaptor.getValue().getUser()).isSameAs(user);
        verify(studentProfileMapper).updateEntityFromRequest(eq(request), any(StudentProfile.class));
        verify(userRepository).findById(USER_ID);
    }

    @Test
    @DisplayName("Should update existing student profile without querying UserRepository")
    void updateCurrentStudentProfile_ShouldUpdateExistingProfile_WhenProfileExists() {
        StudentProfileRequestDTO request = buildRequest(SCHOOL_ID, 10, 10, null);
        SchoolDetail school = buildSchoolDetail();
        StudentProfile existingProfile = buildProfile();
        StudentProfileResponseDTO expectedResponse = buildCompletedResponse();

        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(schoolFacade.findSchoolById(SCHOOL_ID)).thenReturn(Optional.of(school));
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.of(existingProfile));
        when(studentProfileRepository.save(existingProfile)).thenReturn(existingProfile);
        when(studentProfileMapper.toResponseDTO(existingProfile, school)).thenReturn(expectedResponse);

        StudentProfileResponseDTO result = studentProfileService.updateCurrentStudentProfile(request);

        assertThat(result).isEqualTo(expectedResponse);
        verify(studentProfileMapper).updateEntityFromRequest(request, existingProfile);
        verify(studentProfileRepository).save(existingProfile);
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should throw InvalidGradeException when participating grade is less than actual grade")
    void updateCurrentStudentProfile_ShouldThrowInvalidGradeException_WhenParticipatingGradeLessThanActualGrade() {
        StudentProfileRequestDTO request = buildRequest(SCHOOL_ID, 10, 9, null);

        assertThatThrownBy(() -> studentProfileService.updateCurrentStudentProfile(request))
            .isInstanceOf(InvalidGradeException.class)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.COMMON_VALIDATION_FAILED);

        verifyNoInteractions(securityFacade, schoolFacade, studentProfileRepository, userRepository,
            studentProfileMapper);
    }

    @Test
    @DisplayName("Should throw NotFoundException when school does not exist on profile update")
    void updateCurrentStudentProfile_ShouldThrowNotFoundException_WhenSchoolDoesNotExist() {
        StudentProfileRequestDTO request = buildRequest(999L, 9, 10, null);

        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(schoolFacade.findSchoolById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentProfileService.updateCurrentStudentProfile(request))
            .isInstanceOf(NotFoundException.class)
            .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ENTITY_NOT_FOUND);

        verifyNoInteractions(studentProfileRepository, userRepository, studentProfileMapper);
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when creating profile for non-existent user")
    void updateCurrentStudentProfile_ShouldThrowUserNotFoundException_WhenUserDoesNotExist() {
        StudentProfileRequestDTO request = buildRequest(SCHOOL_ID, 9, 10, null);
        SchoolDetail school = buildSchoolDetail();

        when(securityFacade.getCurrentUserId()).thenReturn(Optional.of(USER_ID));
        when(schoolFacade.findSchoolById(SCHOOL_ID)).thenReturn(Optional.of(school));
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentProfileService.updateCurrentStudentProfile(request))
            .isInstanceOf(UserNotFoundException.class);

        verify(studentProfileRepository, never()).save(any());
        verifyNoInteractions(studentProfileMapper);
    }

    @Test
    @DisplayName("Should return true when student profile exists for user")
    void isStudentProfileComplete_ShouldReturnTrue_WhenProfileExists() {
        when(studentProfileRepository.existsById(USER_ID)).thenReturn(true);

        boolean result = studentProfileService.isStudentProfileComplete(USER_ID);

        assertThat(result).isTrue();
        verify(studentProfileRepository).existsById(USER_ID);
    }

    @Test
    @DisplayName("Should return false when student profile does not exist for user")
    void isStudentProfileComplete_ShouldReturnFalse_WhenProfileDoesNotExist() {
        when(studentProfileRepository.existsById(USER_ID)).thenReturn(false);

        boolean result = studentProfileService.isStudentProfileComplete(USER_ID);

        assertThat(result).isFalse();
        verify(studentProfileRepository).existsById(USER_ID);
    }

    @Test
    @DisplayName("Should return StudentProfileDetails when student profile exists")
    void findStudentProfileDetailsByUserId_ShouldReturnDetails_WhenProfileExists() {
        StudentProfile profile = buildProfile();
        StudentProfileDetails details = new StudentProfileDetails(USER_ID, SCHOOL_ID, 9, 10, "Іваненко Олена Петрівна");

        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
        when(studentProfileMapper.toDetails(profile)).thenReturn(details);

        Optional<StudentProfileDetails> result = studentProfileService.findStudentProfileDetailsByUserId(USER_ID);

        assertThat(result).contains(details);
        verify(studentProfileMapper).toDetails(profile);
    }

    @Test
    @DisplayName("Should return empty Optional when student profile does not exist")
    void findStudentProfileDetailsByUserId_ShouldReturnEmpty_WhenProfileDoesNotExist() {
        when(studentProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());

        Optional<StudentProfileDetails> result = studentProfileService.findStudentProfileDetailsByUserId(USER_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(studentProfileMapper);
    }

    @Test
    @DisplayName("Should return empty list when userIds collection is null, empty, or contains only nulls")
    void findStudentProfilesByUserIds_ShouldReturnEmpty_WhenNullOrEmpty() {
        assertThat(studentProfileService.findStudentProfilesByUserIds(null)).isEmpty();
        assertThat(studentProfileService.findStudentProfilesByUserIds(List.of())).isEmpty();
        assertThat(studentProfileService.findStudentProfilesByUserIds(Arrays.asList(null, null))).isEmpty();
        verifyNoInteractions(studentProfileRepository, studentProfileMapper);
    }

    @Test
    @DisplayName("Should deduplicate, filter nulls, and return mapped StudentProfileDetails")
    void findStudentProfilesByUserIds_ShouldReturnMappedDetails_WhenValidIdsProvided() {
        StudentProfile profile = buildProfile();
        StudentProfileDetails details = new StudentProfileDetails(USER_ID, SCHOOL_ID, 9, 10, "Іваненко Олена Петрівна");

        when(studentProfileRepository.findAllById(List.of(USER_ID))).thenReturn(List.of(profile));
        when(studentProfileMapper.toDetails(profile)).thenReturn(details);

        List<StudentProfileDetails> result = studentProfileService.findStudentProfilesByUserIds(
            Arrays.asList(USER_ID, null, USER_ID));

        assertThat(result).containsExactly(details);
        verify(studentProfileRepository).findAllById(List.of(USER_ID));
        verify(studentProfileMapper).toDetails(profile);
    }

    private StudentProfile buildProfile() {
        return StudentProfile.builder()
            .userId(USER_ID)
            .schoolId(SCHOOL_ID)
            .actualGrade(9)
            .participatingGrade(10)
            .teacherName("Іваненко Олена Петрівна")
            .build();
    }

    private SchoolDetail buildSchoolDetail() {
        return SchoolDetail.builder()
            .id(SCHOOL_ID)
            .edboId("12345")
            .name("Гімназія № 87 міста Києва")
            .shortName("Гімназія № 87")
            .settlement("Київ")
            .districtCode("UA8000")
            .districtName("місто Київ")
            .regionCode("UA80")
            .regionName("місто Київ")
            .build();
    }

    private StudentProfileRequestDTO buildRequest(
        Long schoolId,
        Integer actualGrade,
        Integer participatingGrade,
        String teacherName) {
        return StudentProfileRequestDTO.builder()
            .schoolId(schoolId)
            .actualGrade(actualGrade)
            .participatingGrade(participatingGrade)
            .teacherName(teacherName)
            .build();
    }

    private StudentProfileResponseDTO buildCompletedResponse() {
        return StudentProfileResponseDTO.builder()
            .schoolId(SCHOOL_ID)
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
