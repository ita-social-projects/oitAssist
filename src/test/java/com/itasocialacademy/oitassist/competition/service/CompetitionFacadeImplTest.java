package com.itasocialacademy.oitassist.competition.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.itasocialacademy.oitassist.competition.api.dto.CompetitionDetail;
import com.itasocialacademy.oitassist.competition.api.dto.EnrollmentCompetitionStageDetail;
import com.itasocialacademy.oitassist.competition.api.dto.StageDetail;
import com.itasocialacademy.oitassist.competition.dao.enums.CompetitionStatus;
import com.itasocialacademy.oitassist.competition.dao.enums.StageScope;
import com.itasocialacademy.oitassist.competition.dao.enums.StageStatus;
import com.itasocialacademy.oitassist.competition.dao.model.Competition;
import com.itasocialacademy.oitassist.competition.dao.model.CompetitionTourView;
import com.itasocialacademy.oitassist.competition.dao.model.Stage;
import com.itasocialacademy.oitassist.competition.dao.repository.CompetitionRepository;
import com.itasocialacademy.oitassist.competition.dao.repository.StageRepository;
import com.itasocialacademy.oitassist.competition.dao.repository.TourRepository;
import com.itasocialacademy.oitassist.competition.mapper.CompetitionMapper;
import com.itasocialacademy.oitassist.competition.mapper.StageAssembler;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class CompetitionFacadeImplTest {

    private static final Set<CompetitionStatus> STATUSES = Set.of(CompetitionStatus.FINISHED,
        CompetitionStatus.ARCHIVED);
    private static final Pageable PAGEABLE = PageRequest.of(0, 10);

    @Mock
    private CompetitionRepository competitionRepository;

    @Mock
    private CompetitionMapper competitionMapper;

    @Mock
    private TourRepository tourRepository;

    @Mock
    private StageRepository stageRepository;

    @Mock
    private StageAssembler stageAssembler;

    @InjectMocks
    private CompetitionFacadeImpl competitionFacade;

    @Test
    void findTourIdsByCompetitionIds_competitionsWithTours_shouldGroupTourIdsByCompetition() {
        List<CompetitionTourView> views = List.of(view(1L, 100L), view(1L, 101L), view(2L, 102L));
        when(tourRepository.findTourIdsByCompetitionIds(List.of(1L, 2L))).thenReturn(views);

        Map<Long, List<Long>> result = competitionFacade.findTourIdsByCompetitionIds(List.of(1L, 2L));

        assertEquals(Map.of(1L, List.of(100L, 101L), 2L, List.of(102L)), result);
    }

    @Test
    void findTourIdsByCompetitionIds_competitionWithoutTours_shouldOmitItFromResult() {
        List<CompetitionTourView> views = List.of(view(1L, 100L));
        when(tourRepository.findTourIdsByCompetitionIds(List.of(1L, 2L))).thenReturn(views);

        Map<Long, List<Long>> result = competitionFacade.findTourIdsByCompetitionIds(List.of(1L, 2L));

        assertEquals(Map.of(1L, List.of(100L)), result);
    }

    @Test
    void findTourIdsByCompetitionIds_emptyCompetitionIds_shouldReturnEmptyMapWithoutQuerying() {
        Map<Long, List<Long>> result = competitionFacade.findTourIdsByCompetitionIds(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(tourRepository);
    }

    @Test
    void findTourIdsByCompetitionIds_nullCompetitionIds_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> competitionFacade.findTourIdsByCompetitionIds(null));
        verifyNoInteractions(tourRepository);
    }

    @Test
    void findCompetitionsByIdsAndStatuses_matchingCompetitions_shouldReturnMappedPage() {
        Competition competition = Competition.builder()
            .competitionStatus(CompetitionStatus.FINISHED)
            .build();
        CompetitionDetail detail = CompetitionDetail.builder()
            .id(1L)
            .competitionStatus(CompetitionStatus.FINISHED)
            .build();
        when(competitionRepository.findByIdInAndCompetitionStatusIn(List.of(1L), STATUSES, PAGEABLE))
            .thenReturn(new PageImpl<>(List.of(competition), PAGEABLE, 1));
        when(competitionMapper.toCompetitionDetail(competition)).thenReturn(detail);

        Page<CompetitionDetail> result = competitionFacade.findCompetitionsByIdsAndStatuses(List.of(1L), STATUSES,
            PAGEABLE);

        assertEquals(List.of(detail), result.getContent());
    }

    @Test
    void findCompetitionsByIdsAndStatuses_emptyCompetitionIds_shouldReturnEmptyPageWithoutQuerying() {
        Page<CompetitionDetail> result = competitionFacade.findCompetitionsByIdsAndStatuses(List.of(), STATUSES,
            PAGEABLE);

        assertTrue(result.isEmpty());
        assertEquals(PAGEABLE, result.getPageable());
        verifyNoInteractions(competitionRepository);
    }

    @Test
    void findCompetitionsByIdsAndStatuses_emptyStatuses_shouldReturnEmptyPageWithoutQuerying() {
        Page<CompetitionDetail> result = competitionFacade.findCompetitionsByIdsAndStatuses(List.of(1L), Set.of(),
            PAGEABLE);

        assertTrue(result.isEmpty());
        assertEquals(PAGEABLE, result.getPageable());
        verifyNoInteractions(competitionRepository);
    }

    @Test
    void findCompetitionsByIdsAndStatuses_nullCompetitionIds_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class,
            () -> competitionFacade.findCompetitionsByIdsAndStatuses(null, STATUSES, PAGEABLE));
        verifyNoInteractions(competitionRepository);
    }

    @Test
    void findCompetitionsByIdsAndStatuses_nullStatuses_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class,
            () -> competitionFacade.findCompetitionsByIdsAndStatuses(List.of(1L), null, PAGEABLE));
        verifyNoInteractions(competitionRepository);
    }

    @Test
    @DisplayName("findOpenEnrollmentCompetitions returns empty when no competitions in ENROLLMENT status")
    void findOpenEnrollmentCompetitions_noEnrollmentCompetitions_shouldReturnEmptyList() {
        when(competitionRepository.findAllByCompetitionStatus(CompetitionStatus.ENROLLMENT))
            .thenReturn(List.of());

        List<EnrollmentCompetitionStageDetail> result = competitionFacade.findOpenEnrollmentCompetitions("UA4606", 9);

        assertTrue(result.isEmpty());
        verifyNoInteractions(stageRepository);
        verifyNoInteractions(competitionMapper);
        verifyNoInteractions(stageAssembler);
    }

    @Test
    @DisplayName("findOpenEnrollmentCompetitions(district, grade) returns empty when district or grade missing")
    void findOpenEnrollmentCompetitionsFiltered_missingInput_shouldReturnEmpty() {
        assertTrue(competitionFacade.findOpenEnrollmentCompetitions(null, 9).isEmpty());
        assertTrue(competitionFacade.findOpenEnrollmentCompetitions("  ", 9).isEmpty());
        assertTrue(competitionFacade.findOpenEnrollmentCompetitions("UA4606", null).isEmpty());
        verifyNoInteractions(competitionRepository, stageRepository, competitionMapper, stageAssembler);
    }

    @Test
    @DisplayName("findOpenEnrollmentCompetitions(district, grade) queries matching stages and enriches in batch")
    void findOpenEnrollmentCompetitionsFiltered_validInput_shouldFilterAndEnrich() {
        Competition comp1 = Competition.builder().id(1L).competitionStatus(CompetitionStatus.ENROLLMENT).build();
        Competition comp2 = Competition.builder().id(2L).competitionStatus(CompetitionStatus.ENROLLMENT).build();
        Stage firstStage = Stage.builder()
            .id(10L)
            .competitionId(1L)
            .sortPosition((short) 1)
            .scope(StageScope.DISTRICT)
            .status(StageStatus.SCHEDULED)
            .targetDistrictCode("UA4606")
            .minGrade(8)
            .maxGrade(11)
            .build();
        Stage secondStage = Stage.builder()
            .id(11L)
            .competitionId(1L)
            .sortPosition((short) 2)
            .scope(StageScope.CITY)
            .status(StageStatus.SCHEDULED)
            .targetDistrictCode("UA4606")
            .build();
        CompetitionDetail compDetail = CompetitionDetail.builder()
            .id(1L)
            .competitionStatus(CompetitionStatus.ENROLLMENT)
            .build();
        StageDetail stageDetail = StageDetail.builder()
            .id(10L)
            .competitionId(1L)
            .scope(StageScope.DISTRICT)
            .targetDistrictCode("UA4606")
            .targetDistrictName("Львівський район")
            .targetRegionCode("UA46")
            .targetRegionName("Львівська область")
            .build();

        when(competitionRepository.findAllByCompetitionStatus(CompetitionStatus.ENROLLMENT))
            .thenReturn(List.of(comp1, comp2));
        when(stageRepository.findMatchingOpenEnrollmentStages(
            List.of(1L, 2L),
            Set.of(StageScope.DISTRICT, StageScope.CITY),
            StageStatus.SCHEDULED,
            "UA4606",
            9))
            .thenReturn(List.of(firstStage, secondStage));
        when(stageAssembler.toDetails(org.mockito.ArgumentMatchers.<Collection<Stage>>argThat(
            stages -> stages.size() == 1 && stages.contains(firstStage))))
            .thenReturn(List.of(stageDetail));
        when(competitionMapper.toCompetitionDetail(comp1)).thenReturn(compDetail);

        List<EnrollmentCompetitionStageDetail> result = competitionFacade.findOpenEnrollmentCompetitions("  UA4606  ",
            9);

        assertEquals(1, result.size());
        assertEquals(compDetail, result.get(0).competition());
        assertEquals(stageDetail, result.get(0).stage());
        verifyNoInteractions(tourRepository);
    }

    @Test
    void findCompetitionsByIds_existingIds_shouldReturnMappedDetails() {
        Competition first = Competition.builder().id(1L).build();
        Competition second = Competition.builder().id(2L).build();
        CompetitionDetail firstDetail = CompetitionDetail.builder().id(1L).build();
        CompetitionDetail secondDetail = CompetitionDetail.builder().id(2L).build();
        when(competitionRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(first, second));
        when(competitionMapper.toCompetitionDetail(first)).thenReturn(firstDetail);
        when(competitionMapper.toCompetitionDetail(second)).thenReturn(secondDetail);

        List<CompetitionDetail> result = competitionFacade.findCompetitionsByIds(List.of(1L, 2L));

        assertEquals(List.of(firstDetail, secondDetail), result);
    }

    @Test
    void findCompetitionsByIds_emptyIds_shouldReturnEmptyListWithoutQuerying() {
        List<CompetitionDetail> result = competitionFacade.findCompetitionsByIds(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(competitionRepository, competitionMapper);
    }

    @Test
    void findCompetitionsByIds_nullIds_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> competitionFacade.findCompetitionsByIds(null));
        verifyNoInteractions(competitionRepository, competitionMapper);
    }

    @Test
    void findStagesByIds_existingIds_shouldReturnMappedDetails() {
        Stage first = Stage.builder().id(1L).build();
        Stage second = Stage.builder().id(2L).build();
        StageDetail firstDetail = StageDetail.builder().id(1L).build();
        StageDetail secondDetail = StageDetail.builder().id(2L).build();
        when(stageRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(first, second));
        when(stageAssembler.toDetails(List.of(first, second))).thenReturn(List.of(firstDetail, secondDetail));

        List<StageDetail> result = competitionFacade.findStagesByIds(List.of(1L, 2L));

        assertEquals(List.of(firstDetail, secondDetail), result);
    }

    @Test
    void findStagesByIds_emptyIds_shouldReturnEmptyListWithoutQuerying() {
        List<StageDetail> result = competitionFacade.findStagesByIds(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(stageRepository, stageAssembler);
    }

    @Test
    void findStagesByIds_nullIds_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> competitionFacade.findStagesByIds(null));
        verifyNoInteractions(stageRepository, stageAssembler);
    }

    private static CompetitionTourView view(Long competitionId, Long tourId) {
        CompetitionTourView view = mock(CompetitionTourView.class);
        when(view.getCompetitionId()).thenReturn(competitionId);
        when(view.getTourId()).thenReturn(tourId);
        return view;
    }
}