package com.itasocialacademy.oitassist.school.api.interfaces;

import com.itasocialacademy.oitassist.school.api.dto.DistrictDetail;
import com.itasocialacademy.oitassist.school.api.dto.SchoolDetail;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.modulith.NamedInterface;

/**
 * Cross-module entry point into the {@code school} module.
 *
 * <p>
 * This facade is the only sanctioned way for other Spring application modules
 * (e.g. {@code user}, {@code competition}, {@code participation}) to invoke
 * {@code school}-owned use cases.
 * </p>
 */
@NamedInterface("SchoolFacade")
public interface SchoolFacade {
    /**
     * Finds school details by its unique identifier.
     *
     * @param schoolId the ID of the school
     * @return an {@code Optional} containing {@link SchoolDetail} if found, or
     *         empty otherwise
     */
    Optional<SchoolDetail> findSchoolById(Long schoolId);

    /**
     * Checks if a school with the given ID exists.
     *
     * @param schoolId the ID of the school
     * @return {@code true} if the school exists, {@code false} otherwise
     */
    boolean existsSchoolById(Long schoolId);

    /**
     * Checks if a district with the given KATOTTG code exists.
     *
     * @param districtCode the district code
     * @return {@code true} if the district exists, {@code false} otherwise
     */
    boolean existsDistrictByCode(String districtCode);

    /**
     * Finds district details (including region info) by its code.
     *
     * @param districtCode the district code
     * @return an {@code Optional} containing {@link DistrictDetail} if found, or
     *         empty otherwise
     */
    Optional<DistrictDetail> findDistrictByCode(String districtCode);

    /**
     * Batch-loads district details (including region info) for the given codes.
     *
     * @param districtCodes collection of district codes
     * @return list of matching {@link DistrictDetail}s, or an empty list if input
     *         is null/empty
     */
    List<DistrictDetail> findDistrictsByCodes(Collection<String> districtCodes);

    /**
     * Batch-loads school details (including district and region info) for the given
     * IDs.
     *
     * @param schoolIds collection of school IDs
     * @return list of matching {@link SchoolDetail}s, or an empty list if input is
     *         null/empty
     */
    List<SchoolDetail> findSchoolsByIds(Collection<Long> schoolIds);
}
