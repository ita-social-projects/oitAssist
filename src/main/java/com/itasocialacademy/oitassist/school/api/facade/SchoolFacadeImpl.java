package com.itasocialacademy.oitassist.school.api.facade;

import com.itasocialacademy.oitassist.school.api.dto.DistrictDetail;
import com.itasocialacademy.oitassist.school.api.dto.SchoolDetail;
import com.itasocialacademy.oitassist.school.api.interfaces.SchoolFacade;
import com.itasocialacademy.oitassist.school.dao.repository.DistrictRepository;
import com.itasocialacademy.oitassist.school.dao.repository.SchoolRepository;
import com.itasocialacademy.oitassist.school.mapper.DistrictMapper;
import com.itasocialacademy.oitassist.school.mapper.SchoolMapper;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link SchoolFacade}.
 */
@Service
@RequiredArgsConstructor
public class SchoolFacadeImpl implements SchoolFacade {
    private final SchoolRepository schoolRepository;
    private final SchoolMapper schoolMapper;
    private final DistrictRepository districtRepository;
    private final DistrictMapper districtMapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<SchoolDetail> findSchoolById(Long schoolId) {
        if (schoolId == null) {
            return Optional.empty();
        }

        return schoolRepository.findDetailedById(schoolId)
            .map(schoolMapper::toDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsSchoolById(Long schoolId) {
        if (schoolId == null) {
            return false;
        }
        return schoolRepository.existsById(schoolId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsDistrictByCode(String districtCode) {
        if (districtCode == null || districtCode.isBlank()) {
            return false;
        }
        return districtRepository.existsById(districtCode);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DistrictDetail> findDistrictByCode(String districtCode) {
        if (districtCode == null || districtCode.isBlank()) {
            return Optional.empty();
        }
        return districtRepository.findDetailedByCode(districtCode)
            .map(districtMapper::toDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DistrictDetail> findDistrictsByCodes(Collection<String> districtCodes) {
        if (districtCodes == null || districtCodes.isEmpty()) {
            return List.of();
        }
        List<String> validCodes = districtCodes.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .toList();
        if (validCodes.isEmpty()) {
            return List.of();
        }
        return districtRepository.findAllDetailedByCodeIn(validCodes).stream()
            .map(districtMapper::toDetail)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchoolDetail> findSchoolsByIds(Collection<Long> schoolIds) {
        if (schoolIds == null || schoolIds.isEmpty()) {
            return List.of();
        }
        List<Long> validIds = schoolIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (validIds.isEmpty()) {
            return List.of();
        }
        return schoolRepository.findAllDetailedByIdIn(validIds).stream()
            .map(schoolMapper::toDetail)
            .toList();
    }
}
