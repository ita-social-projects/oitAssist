package com.itasocialacademy.oitassist.competition.service;

import com.itasocialacademy.oitassist.competition.api.CompetitionFacade;
import com.itasocialacademy.oitassist.competition.api.dto.CompetitionDetail;
import com.itasocialacademy.oitassist.competition.api.dto.CompetitionTreeDetail;
import com.itasocialacademy.oitassist.competition.api.dto.EnrollmentCompetitionStageDetail;
import com.itasocialacademy.oitassist.competition.api.dto.StageDetail;
import com.itasocialacademy.oitassist.competition.api.dto.StageTreeDetail;
import com.itasocialacademy.oitassist.competition.api.dto.TourDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.CompetitionStatus;
import com.itasocialacademy.oitassist.competition.dao.enums.StageScope;
import com.itasocialacademy.oitassist.competition.dao.enums.StageStatus;
import com.itasocialacademy.oitassist.competition.dao.model.Competition;
import com.itasocialacademy.oitassist.competition.dao.model.CompetitionTourView;
import com.itasocialacademy.oitassist.competition.dao.model.Stage;
import com.itasocialacademy.oitassist.competition.dao.model.Tour;
import com.itasocialacademy.oitassist.competition.dao.repository.CompetitionRepository;
import com.itasocialacademy.oitassist.competition.dao.repository.StageRepository;
import com.itasocialacademy.oitassist.competition.dao.repository.TourRepository;
import com.itasocialacademy.oitassist.competition.mapper.CompetitionMapper;
import com.itasocialacademy.oitassist.competition.mapper.StageAssembler;
import com.itasocialacademy.oitassist.competition.mapper.TourMapper;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class CompetitionFacadeImpl implements CompetitionFacade {
    private static final String COMPETITION_ID_MUST_NOT_BE_NULL = "competitionId must not be null";
    private static final Set<StageScope> ENROLLMENT_STAGE_SCOPES = Set.of(StageScope.DISTRICT, StageScope.CITY);
    private static final String STAGE_ID_MUST_NOT_BE_NULL = "stageId must not be null";
    private final CompetitionRepository competitionRepository;
    private final StageRepository stageRepository;
    private final TourRepository tourRepository;
    private final CompetitionMapper competitionMapper;
    private final StageAssembler stageAssembler;
    private final TourMapper tourMapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<CompetitionDetail> findCompetitionById(Long competitionId) {
        Objects.requireNonNull(competitionId, COMPETITION_ID_MUST_NOT_BE_NULL);
        return competitionRepository.findById(competitionId)
            .map(competitionMapper::toCompetitionDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StageDetail> findStageById(Long stageId) {
        Objects.requireNonNull(stageId, STAGE_ID_MUST_NOT_BE_NULL);
        return stageRepository.findById(stageId)
            .map(stageAssembler::toDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TourDetail> findTourById(Long tourId) {
        Objects.requireNonNull(tourId, "tourId must not be null");
        return tourRepository.findById(tourId)
            .map(tourMapper::toTourDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StageDetail> findStagesByCompetitionId(Long competitionId) {
        Objects.requireNonNull(competitionId, COMPETITION_ID_MUST_NOT_BE_NULL);
        List<Stage> stages = stageRepository.findAllByCompetitionIdOrderBySortPositionAsc(competitionId);
        return stageAssembler.toDetails(stages);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompetitionTreeDetail> findCompetitionTreeByCompetitionId(Long competitionId) {
        Objects.requireNonNull(competitionId, COMPETITION_ID_MUST_NOT_BE_NULL);

        return competitionRepository.findById(competitionId)
            .map(this::buildTreeDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TourDetail> findToursByIds(List<Long> tourIds) {
        Objects.requireNonNull(tourIds, "tourIds must not be null");
        if (tourIds.isEmpty()) {
            return List.of();
        }
        return tourRepository.findAllById(tourIds).stream()
            .map(tourMapper::toTourDetail)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompetitionDetail> findCompetitionsByIdsAndStatuses(
        Collection<Long> competitionIds,
        Set<CompetitionStatus> statuses,
        Pageable pageable) {
        Objects.requireNonNull(competitionIds, "competitionIds must not be null");
        Objects.requireNonNull(statuses, "statuses must not be null");
        if (competitionIds.isEmpty() || statuses.isEmpty()) {
            return Page.empty(pageable);
        }
        return competitionRepository
            .findByIdInAndCompetitionStatusIn(competitionIds, statuses, pageable)
            .map(competitionMapper::toCompetitionDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, List<Long>> findTourIdsByCompetitionIds(Collection<Long> competitionIds) {
        Objects.requireNonNull(competitionIds, COMPETITION_ID_MUST_NOT_BE_NULL);
        if (competitionIds.isEmpty()) {
            return Map.of();
        }
        return tourRepository.findTourIdsByCompetitionIds(competitionIds).stream()
            .collect(Collectors.groupingBy(
                CompetitionTourView::getCompetitionId,
                Collectors.mapping(CompetitionTourView::getTourId, Collectors.toList())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompetitionDetail> findCompetitionsByIds(Collection<Long> competitionIds) {
        Objects.requireNonNull(competitionIds, COMPETITION_ID_MUST_NOT_BE_NULL);
        if (competitionIds.isEmpty()) {
            return List.of();
        }
        return competitionRepository.findAllById(competitionIds).stream()
            .map(competitionMapper::toCompetitionDetail)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StageDetail> findStagesByIds(Collection<Long> stageIds) {
        Objects.requireNonNull(stageIds, STAGE_ID_MUST_NOT_BE_NULL);
        if (stageIds.isEmpty()) {
            return List.of();
        }
        return stageAssembler.toDetails(stageRepository.findAllById(stageIds));
    }

    private CompetitionTreeDetail buildTreeDetail(Competition competitionEntity) {
        CompetitionDetail competitionDetail = competitionMapper.toCompetitionDetail(competitionEntity);

        List<Stage> stages = stageRepository
            .findAllByCompetitionIdOrderBySortPositionAsc(competitionEntity.getId());

        if (stages.isEmpty()) {
            return new CompetitionTreeDetail(competitionDetail, Collections.emptyList());
        }

        List<Long> stageIds = stages.stream().map(Stage::getId).toList();
        List<Tour> allTours = tourRepository.findAllByStageIdInOrderBySortPositionAsc(stageIds);

        Map<Long, List<TourDetail>> toursByStage = allTours.stream()
            .collect(Collectors.groupingBy(
                Tour::getStageId,
                Collectors.mapping(tourMapper::toTourDetail, Collectors.toList())));

        List<StageTreeDetail> stageTrees = stageAssembler.toDetails(stages).stream()
            .map(stageDetail -> new StageTreeDetail(
                stageDetail,
                toursByStage.getOrDefault(stageDetail.id(), Collections.emptyList())))
            .toList();

        return new CompetitionTreeDetail(competitionDetail, stageTrees);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentCompetitionStageDetail> findOpenEnrollmentCompetitions(
        String districtCode,
        Integer participatingGrade) {
        if (districtCode == null || districtCode.isBlank() || participatingGrade == null) {
            return List.of();
        }

        List<Competition> openCompetitions = competitionRepository
            .findAllByCompetitionStatus(CompetitionStatus.ENROLLMENT);
        if (openCompetitions.isEmpty()) {
            return List.of();
        }

        List<Long> competitionIds = openCompetitions.stream()
            .map(Competition::getId)
            .toList();

        List<Stage> stages = stageRepository.findMatchingOpenEnrollmentStages(
            competitionIds,
            ENROLLMENT_STAGE_SCOPES,
            StageStatus.SCHEDULED,
            districtCode.trim(),
            participatingGrade);

        return assembleOpenEnrollmentDetails(openCompetitions, stages);
    }

    private List<EnrollmentCompetitionStageDetail> assembleOpenEnrollmentDetails(
        List<Competition> openCompetitions,
        List<Stage> matchingStages) {
        if (matchingStages.isEmpty()) {
            return List.of();
        }

        Map<Long, Stage> initialStageByCompetitionId = matchingStages.stream()
            .collect(Collectors.toMap(
                Stage::getCompetitionId,
                Function.identity(),
                (existing, replacement) -> existing));

        Map<Long, StageDetail> stageDetailByCompetitionId = stageAssembler
            .toDetails(initialStageByCompetitionId.values())
            .stream()
            .collect(Collectors.toMap(StageDetail::competitionId, Function.identity()));

        return openCompetitions.stream()
            .filter(competition -> stageDetailByCompetitionId.containsKey(competition.getId()))
            .map(competition -> new EnrollmentCompetitionStageDetail(
                competitionMapper.toCompetitionDetail(competition),
                stageDetailByCompetitionId.get(competition.getId())))
            .toList();
    }
}
