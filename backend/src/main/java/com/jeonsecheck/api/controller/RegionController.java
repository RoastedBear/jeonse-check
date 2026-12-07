package com.jeonsecheck.api.controller;

import com.jeonsecheck.api.dto.PageResponse;
import com.jeonsecheck.api.dto.RegionBuildingResponse;
import com.jeonsecheck.api.dto.RegionSummaryResponse;
import com.jeonsecheck.api.service.BuildingService;
import com.jeonsecheck.api.service.RegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "지역", description = "구별 요약 및 건물 목록")
@RestController
@RequestMapping(value = "/api/regions", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class RegionController {

    private final RegionService regionService;
    private final BuildingService buildingService;

    /** A-01: 구 목록 + 평균 전세가율, 위험 건물 수 */
    @Operation(summary = "구 목록 조회", description = "서울 25개 구별 평균 전세가율과 위험 건물 수를 반환합니다.")
    @GetMapping
    public List<RegionSummaryResponse> getRegions() {
        return regionService.getRegionSummaries();
    }

    /** A-04: 구 내 건물 목록 */
    @Operation(summary = "구 내 건물 목록", description = "구 코드로 건물 목록을 조회합니다. riskLevel 필터와 sort(ratio/name) 지원.")
    @GetMapping("/{lawdCd}/buildings")
    public PageResponse<RegionBuildingResponse> getBuildingsByRegion(
            @PathVariable String lawdCd,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(defaultValue = "ratio") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return buildingService.getBuildingsByRegion(lawdCd, riskLevel, sort, page, size);
    }
}
