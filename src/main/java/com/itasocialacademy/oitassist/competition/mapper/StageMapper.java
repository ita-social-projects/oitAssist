package com.itasocialacademy.oitassist.competition.mapper;

import com.itasocialacademy.oitassist.competition.api.dto.StageDetail;
import com.itasocialacademy.oitassist.competition.dao.model.Stage;
import com.itasocialacademy.oitassist.competition.dto.request.CreateStageRequest;
import com.itasocialacademy.oitassist.competition.dto.response.StageResponse;
import com.itasocialacademy.oitassist.school.api.dto.DistrictDetail;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface StageMapper {
    Stage toEntity(CreateStageRequest request);

    /**
     * Maps a stage without district names (names/region fields stay {@code null}).
     * Prefer the overload with {@link DistrictDetail} when names are needed.
     */
    StageResponse toResponse(Stage entity);

    /**
     * Maps a stage and fills the target district/region names from the provided
     * {@code district} (may be {@code null} for stages without targeting).
     */
    @Mapping(target = "targetDistrictName", source = "district.name")
    @Mapping(target = "targetRegionCode", source = "district.regionCode")
    @Mapping(target = "targetRegionName", source = "district.regionName")
    StageResponse toResponse(Stage entity, DistrictDetail district);

    StageDetail toStageDetail(Stage entity);

    @Mapping(target = "targetDistrictName", source = "district.name")
    @Mapping(target = "targetRegionCode", source = "district.regionCode")
    @Mapping(target = "targetRegionName", source = "district.regionName")
    StageDetail toStageDetail(Stage entity, DistrictDetail district);
}
