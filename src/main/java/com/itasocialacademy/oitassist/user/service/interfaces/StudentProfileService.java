package com.itasocialacademy.oitassist.user.service.interfaces;

import com.itasocialacademy.oitassist.user.api.dto.StudentProfileDetails;
import com.itasocialacademy.oitassist.user.dao.dto.request.StudentProfileRequestDTO;
import com.itasocialacademy.oitassist.user.dao.dto.response.StudentProfileResponseDTO;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentProfileService {
    StudentProfileResponseDTO getCurrentStudentProfile();

    StudentProfileResponseDTO updateCurrentStudentProfile(StudentProfileRequestDTO request);

    boolean isStudentProfileComplete(Long userId);

    Optional<StudentProfileDetails> findStudentProfileDetailsByUserId(Long userId);

    List<StudentProfileDetails> findStudentProfilesByUserIds(Collection<Long> userIds);
}
