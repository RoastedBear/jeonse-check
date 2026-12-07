package com.jeonsecheck.api.controller;

import com.jeonsecheck.api.dto.*;
import com.jeonsecheck.api.service.BuildingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "건물", description = "건물 검색, 상세, 거래 내역")
@RestController
@RequestMapping(value = "/api/buildings", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class BuildingController {

    private final BuildingService buildingService;

    /** A-02: 건물 검색 */
    @Operation(summary = "건물 검색", description = "건물명·법정동·지번으로 검색합니다. keyword는 2자 이상이어야 합니다.")
    @GetMapping("/search")
    public List<BuildingSearchResponse> search(
            @RequestParam String keyword,
            @RequestParam(required = false) String lawdCd) {
        return buildingService.search(keyword, lawdCd);
    }

    /** A-03: 위험 건물 목록 */
    @Operation(summary = "위험 건물 목록", description = "전세가율이 minRatio 이상인 건물을 높은 순으로 반환합니다.")
    @GetMapping("/risky")
    public PageResponse<RiskyBuildingResponse> getRiskyBuildings(
            @RequestParam(required = false) String lawdCd,
            @RequestParam(defaultValue = "70") BigDecimal minRatio,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return buildingService.getRiskyBuildings(lawdCd, minRatio, page, size);
    }

    /** A-05: 건물 상세 */
    @Operation(summary = "건물 상세", description = "건물 정보와 면적 구간별 전세가율 통계를 반환합니다.")
    @GetMapping("/{id}")
    public BuildingDetailResponse getBuilding(@PathVariable Long id) {
        return buildingService.getBuildingDetail(id);
    }

    /** A-06: 월별 추이 */
    @Operation(summary = "월별 매매·전세 추이", description = "최근 12개월 월별 평균 매매가와 전세 보증금을 반환합니다. 거래 없는 달은 null.")
    @GetMapping("/{id}/monthly")
    public MonthlyResponse getMonthly(
            @PathVariable Long id,
            @RequestParam int areaGroup) {
        return buildingService.getMonthly(id, areaGroup);
    }

    /** A-07: 매매 내역 */
    @Operation(summary = "매매 내역", description = "건물의 매매 거래 내역을 최신순으로 반환합니다.")
    @GetMapping("/{id}/trades")
    public PageResponse<TradeItemResponse> getTrades(
            @PathVariable Long id,
            @RequestParam(required = false) Integer areaGroup,
            @RequestParam(defaultValue = "false") boolean includeCancelled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return buildingService.getTrades(id, areaGroup, includeCancelled, page, size);
    }

    /** A-08: 전월세 내역 */
    @Operation(summary = "전월세 내역", description = "건물의 전월세 거래 내역을 최신순으로 반환합니다. type=JEONSE|MONTHLY")
    @GetMapping("/{id}/rents")
    public PageResponse<RentItemResponse> getRents(
            @PathVariable Long id,
            @RequestParam(required = false) Integer areaGroup,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return buildingService.getRents(id, areaGroup, type, page, size);
    }
}
