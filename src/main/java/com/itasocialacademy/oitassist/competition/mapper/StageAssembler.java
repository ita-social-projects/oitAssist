package com.itasocialacademy.oitassist.competition.mapper;

import com.itasocialacademy.oitassist.competition.api.dto.StageDetail;
import com.itasocialacademy.oitassist.competition.dao.model.Stage;
import com.itasocialacademy.oitassist.competition.dto.response.StageResponse;
import com.itasocialacademy.oitassist.school.api.dto.DistrictDetail;
import com.itasocialacademy.oitassist.school.api.interfaces.SchoolFacade;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Stage} entities to {@link StageResponse} / {@link StageDetail}
 * and enriches them with target district and region names obtained from
 * {@link SchoolFacade}.
 *
 * <p>
 * For a single stage one facade call is made; for a list of stages all unique
 * district codes are resolved with a single batch call (no N+1).
 * </p>
 */
@Component
@RequiredArgsConstructor
public class StageAssembler {
    private final StageMapper stageMapper;
    private final SchoolFacade schoolFacade;

    public StageResponse toResponse(Stage stage) {
        return stageMapper.toResponse(stage, findDistrict(stage));
    }

    public List<StageResponse> toResponses(Collection<Stage> stages) {
        Map<String, DistrictDetail> districts = loadDistricts(stages);
        return stages.stream()
            .map(stage -> stageMapper.toResponse(stage, resolveDistrict(districts, stage)))
            .toList();
    }

    public StageDetail toDetail(Stage stage) {
        return stageMapper.toStageDetail(stage, findDistrict(stage));
    }

    public List<StageDetail> toDetails(Collection<Stage> stages) {
        Map<String, DistrictDetail> districts = loadDistricts(stages);
        return stages.stream()
            .map(stage -> stageMapper.toStageDetail(stage, resolveDistrict(districts, stage)))
            .toList();
    }

    private DistrictDetail resolveDistrict(Map<String, DistrictDetail> districts, Stage stage) {
        String code = stage.getTargetDistrictCode();
        return code == null ? null : districts.get(code);
    }

    private DistrictDetail findDistrict(Stage stage) {
        if (stage.getTargetDistrictCode() == null) {
            return null;
        }
        return schoolFacade.findDistrictByCode(stage.getTargetDistrictCode()).orElse(null);
    }

    private Map<String, DistrictDetail> loadDistricts(Collection<Stage> stages) {
        List<String> codes = stages.stream()
            .map(Stage::getTargetDistrictCode)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (codes.isEmpty()) {
            return Map.of();
        }
        return schoolFacade.findDistrictsByCodes(codes).stream()
            .collect(Collectors.toMap(DistrictDetail::code, Function.identity(), (first, second) -> first));
    }
}
