package com.itasocialacademy.oitassist.user.service;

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
import com.itasocialacademy.oitassist.user.service.interfaces.StudentProfileService;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class StudentProfileServiceImpl implements StudentProfileService {
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final SchoolFacade schoolFacade;
    private final SecurityFacade securityFacade;
    private final StudentProfileMapper studentProfileMapper;

    @Override
    @Transactional(readOnly = true)
    public StudentProfileResponseDTO getCurrentStudentProfile() {
        Long userId = getCurrentUserIdOrThrow();

        StudentProfile profile = studentProfileRepository.findById(userId).orElse(null);
        if (profile == null) {
            return StudentProfileResponseDTO.builder()
                .completed(false)
                .build();
        }

        SchoolDetail school = getSchoolOrThrow(profile.getSchoolId());
        return studentProfileMapper.toResponseDTO(profile, school);
    }

    @Override
    @Transactional
    public StudentProfileResponseDTO updateCurrentStudentProfile(StudentProfileRequestDTO request) {
        validateGrades(request);

        Long userId = getCurrentUserIdOrThrow();
        SchoolDetail school = getSchoolOrThrow(request.getSchoolId());

        StudentProfile profile = studentProfileRepository.findById(userId)
            .orElseGet(() -> createNewProfile(userId));

        studentProfileMapper.updateEntityFromRequest(request, profile);
        StudentProfile savedProfile = studentProfileRepository.save(profile);

        return studentProfileMapper.toResponseDTO(savedProfile, school);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isStudentProfileComplete(Long userId) {
        return studentProfileRepository.existsById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StudentProfileDetails> findStudentProfileDetailsByUserId(Long userId) {
        return studentProfileRepository.findById(userId).map(studentProfileMapper::toDetails);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentProfileDetails> findStudentProfilesByUserIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        List<Long> validIds = userIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (validIds.isEmpty()) {
            return List.of();
        }
        return studentProfileRepository.findAllById(validIds).stream()
            .map(studentProfileMapper::toDetails)
            .toList();
    }

    private Long getCurrentUserIdOrThrow() {
        return securityFacade.getCurrentUserId().orElseThrow(UserAuthorizationException::new);
    }

    private void validateGrades(StudentProfileRequestDTO request) {
        if (request.getParticipatingGrade() < request.getActualGrade()) {
            throw new InvalidGradeException();
        }
    }

    private StudentProfile createNewProfile(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
        return StudentProfile.builder()
            .user(user)
            .build();
    }

    private SchoolDetail getSchoolOrThrow(Long schoolId) {
        return schoolFacade.findSchoolById(schoolId)
            .orElseThrow(() -> new NotFoundException(
                "School with id %d not found".formatted(schoolId),
                ErrorCode.ENTITY_NOT_FOUND));
    }
}
