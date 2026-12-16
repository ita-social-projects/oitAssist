package com.itasocialacademy.oitassist.school.dao.repository;

import com.itasocialacademy.oitassist.school.dao.model.District;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DistrictRepository extends JpaRepository<District, String> {
    List<District> findAllByRegionCodeOrderByNameAsc(String regionCode);

    @EntityGraph(attributePaths = {"region"})
    Optional<District> findDetailedByCode(String code);

    @EntityGraph(attributePaths = {"region"})
    List<District> findAllDetailedByCodeIn(Collection<String> codes);
}
