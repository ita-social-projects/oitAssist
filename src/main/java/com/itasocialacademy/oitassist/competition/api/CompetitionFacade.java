package com.itasocialacademy.oitassist.competition.api;

import com.itasocialacademy.oitassist.competition.api.dto.CompetitionDetail;
import com.itasocialacademy.oitassist.competition.api.dto.CompetitionTreeDetail;
import com.itasocialacademy.oitassist.competition.api.dto.EnrollmentCompetitionStageDetail;
import com.itasocialacademy.oitassist.competition.api.dto.StageDetail;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.CompetitionStatus;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Read-only facade exposing minimal Competition/Stage/Tour lookups to other
 * modules (e.g. {@code participation}, {@code competitionhistory},
 * {@code evaluation}). Deliberately returns DTOs rather than JPA entities to
 * keep {@code competition}'s persistence model private and to ensure callers
 * can't bypass the business rules enforced by {@code HierarchyValidator} /
 * {@code CompetitionServiceImpl}.
 */
public interface CompetitionFacade {
    /**
     * Retrieves a competition by its ID.
     *
     * @param competitionId Competition ID, must not be {@code null}
     * @return the competition details, or empty if no competition with this ID
     *         exists
     */
    Optional<CompetitionDetail> findCompetitionById(Long competitionId);

    /**
     * Retrieves a stage by its ID.
     *
     * @param stageId Stage ID, must not be {@code null}
     * @return the stage details, or empty if no stage with this ID exists
     */
    Optional<StageDetail> findStageById(Long stageId);

    /**
     * Retrieves a tour by its ID.
     *
     * @param tourId Tour ID, must not be {@code null}
     * @return the tour details, or empty if no tour with this ID exists
     */
    Optional<TourDetail> findTourById(Long tourId);

    /**
     * Retrieves all stages belonging to a competition, ordered by their sort
     * position.
     *
     * @param competitionId Competition ID, must not be {@code null}
     * @return stages of the competition in order, or an empty list if the
     *         competition has no stages (or does not exist)
     */
    List<StageDetail> findStagesByCompetitionId(Long competitionId);

    /**
     * Retrieves the full hierarchy of a competition — the competition itself
     * together with all its stages and, for each stage, its tours — in a single
     * nested response.
     *
     * @param competitionId Competition ID, must not be {@code null}
     * @return the competition tree, or empty if no competition with this ID exists
     */
    Optional<CompetitionTreeDetail> findCompetitionTreeByCompetitionId(Long competitionId);

    /**
     * Retrieves tours by their IDs.
     *
     * @param tourIds Tour IDs, must not be {@code null} (an empty list yields an
     *                empty result)
     * @return the tours found for the given IDs, in unspecified order; IDs with no
     *         matching tour are silently omitted, so the result may be smaller than
     *         {@code tourIds}
     */
    List<TourDetail> findToursByIds(List<Long> tourIds);

    /**
     * Retrieves a page of competitions with the given IDs and statuses.
     *
     * @param competitionIds Competition IDs, must not be {@code null} (an empty
     *                       collection yields an empty page)
     * @param statuses       Competition statuses to keep, must not be {@code null}
     * @param pageable       Pagination and sorting information, must not be
     *                       {@code null}
     * @return a page of matching competitions; IDs with no matching competition are
     *         silently omitted
     */
    Page<CompetitionDetail> findCompetitionsByIdsAndStatuses(
        Collection<Long> competitionIds,
        Set<CompetitionStatus> statuses,
        Pageable pageable);

    /**
     * Retrieves the IDs of all tours belonging to the given competitions, grouped
     * by competition. A tour belongs to a competition through its stage.
     *
     * @param competitionIds Competition IDs, must not be {@code null} (an empty
     *                       collection yields an empty map)
     * @return a map from competition ID to the IDs of its tours, in unspecified
     *         order; competitions that have no tours (or do not exist) are not
     *         present in the map
     */
    Map<Long, List<Long>> findTourIdsByCompetitionIds(Collection<Long> competitionIds);

    /**
     * Retrieves competitions currently open for enrollment whose entry-level stage
     * ({@code DISTRICT} or {@code CITY} in {@code SCHEDULED} status) matches the
     * student's district and participating grade.
     *
     * @param districtCode       student's school district KATOTTG code
     * @param participatingGrade student's participating grade (1..11)
     * @return matching open enrollment competition stage details enriched with
     *         district/region names, or an empty list if inputs are missing or no
     *         stages match
     */
    List<EnrollmentCompetitionStageDetail> findOpenEnrollmentCompetitions(
        String districtCode,
        Integer participatingGrade);

    /**
     * Retrieves competitions by their IDs.
     *
     * @param competitionIds Competition IDs, must not be {@code null} (an empty
     *                       collection yields an empty result)
     * @return the competitions found for the given IDs, in unspecified order; IDs
     *         with no matching competition are silently omitted, so the result may
     *         be smaller than {@code competitionIds}
     */
    List<CompetitionDetail> findCompetitionsByIds(Collection<Long> competitionIds);

    /**
     * Retrieves stages by their IDs.
     *
     * @param stageIds Stage IDs, must not be {@code null} (an empty collection
     *                 yields an empty result)
     * @return the stages found for the given IDs, in unspecified order; IDs with no
     *         matching stage are silently omitted, so the result may be smaller
     *         than {@code stageIds}
     */
    List<StageDetail> findStagesByIds(Collection<Long> stageIds);
}