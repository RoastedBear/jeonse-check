package com.jeonsecheck.api.service;

import com.jeonsecheck.api.dto.*;
import com.jeonsecheck.domain.entity.Building;
import com.jeonsecheck.domain.entity.BuildingStat;
import com.jeonsecheck.domain.entity.RiskLevel;
import com.jeonsecheck.domain.repository.BuildingQueryRepository;
import com.jeonsecheck.domain.repository.BuildingRepository;
import com.jeonsecheck.domain.repository.BuildingStatRepository;
import com.jeonsecheck.global.exception.BusinessException;
import com.jeonsecheck.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BuildingService {

    private final BuildingRepository buildingRepository;
    private final BuildingStatRepository buildingStatRepository;
    private final BuildingQueryRepository buildingQueryRepository;
    private final RegionService regionService;
    private final JdbcTemplate jdbcTemplate;

    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy-MM");

    /** A-02: 건물 검색 (QueryDSL) */
    public List<BuildingSearchResponse> search(String keyword, String lawdCd) {
        if (keyword == null || keyword.trim().length() < 2) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "검색어는 2자 이상이어야 합니다.");
        }
        Map<String, String> nameMap = regionService.getNameMap();
        return buildingQueryRepository.searchBuildings(keyword.trim(), lawdCd)
                .stream()
                .map(b -> new BuildingSearchResponse(b.getId(), b.getName(), buildAddress(b, nameMap)))
                .collect(Collectors.toList());
    }

    /** A-03: 위험 건물 목록 (JdbcTemplate — building_stat + building JOIN, 전세가율 높은 순) */
    @Cacheable(value = "riskyBuildings", key = "(#lawdCd ?: 'all') + ':' + #minRatio + ':' + #page + ':' + #size")
    public PageResponse<RiskyBuildingResponse> getRiskyBuildings(String lawdCd, BigDecimal minRatio, int page, int size) {
        Map<String, String> nameMap = regionService.getNameMap();

        List<Object> params = new ArrayList<>(List.of(minRatio));
        String filter = lawdCd != null ? " AND b.lawd_cd = ?" : "";
        if (lawdCd != null) params.add(lawdCd);

        String countSql = "SELECT COUNT(*) FROM building_stat s JOIN building b ON b.id = s.building_id WHERE s.jeonse_ratio >= ?" + filter;
        Long total = jdbcTemplate.queryForObject(countSql, Long.class, params.toArray());

        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(size);
        pageParams.add((long) page * size);

        String sql = """
                SELECT b.id, b.name, b.lawd_cd, b.umd_name, b.jibun,
                       s.area_group, s.jeonse_ratio, s.risk_level
                FROM building_stat s
                JOIN building b ON b.id = s.building_id
                WHERE s.jeonse_ratio >= ?
                """ + filter + """
                ORDER BY s.jeonse_ratio DESC
                LIMIT ? OFFSET ?
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, pageParams.toArray());
        List<RiskyBuildingResponse> content = rows.stream().map(row -> {
            String sggName = nameMap.getOrDefault((String) row.get("lawd_cd"), "");
            int ag = ((Number) row.get("area_group")).intValue();
            return new RiskyBuildingResponse(
                    ((Number) row.get("id")).longValue(),
                    (String) row.get("name"),
                    "서울 " + sggName + " " + row.get("umd_name") + " " + row.get("jibun"),
                    ag, areaLabel(ag),
                    (BigDecimal) row.get("jeonse_ratio"),
                    (String) row.get("risk_level"));
        }).collect(Collectors.toList());

        return PageResponse.of(new PageImpl<>(content, PageRequest.of(page, size), total != null ? total : 0));
    }

    /** A-04: 구 내 건물 목록 (JdbcTemplate — 건물별 최고 위험 구간) */
    public PageResponse<RegionBuildingResponse> getBuildingsByRegion(
            String lawdCd, String riskLevelStr, String sort, int page, int size) {
        regionService.validateLawdCd(lawdCd);
        Map<String, String> nameMap = regionService.getNameMap();
        String sggName = nameMap.getOrDefault(lawdCd, "");

        if (riskLevelStr != null) parseRiskLevel(riskLevelStr);

        String havingClause = riskLevelStr != null
                ? " HAVING (SELECT s2.risk_level FROM building_stat s2 WHERE s2.building_id = b.id ORDER BY s2.jeonse_ratio DESC LIMIT 1) = ?"
                : "";
        String orderBy = "name".equals(sort) ? "b.name ASC" : "max_ratio DESC";

        String innerSql = """
                SELECT b.id, b.name, b.umd_name, b.jibun,
                       MAX(s.jeonse_ratio) AS max_ratio,
                       (SELECT s2.risk_level FROM building_stat s2 WHERE s2.building_id = b.id
                        ORDER BY s2.jeonse_ratio DESC LIMIT 1) AS top_risk
                FROM building b
                LEFT JOIN building_stat s ON s.building_id = b.id
                WHERE b.lawd_cd = ?
                GROUP BY b.id, b.name, b.umd_name, b.jibun
                """ + havingClause;

        // 공통 파라미터 (lawdCd + 선택적 riskLevel)
        List<Object> baseParams = new ArrayList<>(List.of(lawdCd));
        if (riskLevelStr != null) baseParams.add(riskLevelStr.toUpperCase());

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM (" + innerSql + ") t", Long.class, baseParams.toArray());

        List<Object> pageParams = new ArrayList<>(baseParams);
        pageParams.add(size);
        pageParams.add((long) page * size);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                innerSql + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?", pageParams.toArray());

        List<RegionBuildingResponse> content = rows.stream().map(row -> new RegionBuildingResponse(
                ((Number) row.get("id")).longValue(),
                (String) row.get("name"),
                "서울 " + sggName + " " + row.get("umd_name") + " " + row.get("jibun"),
                (BigDecimal) row.get("max_ratio"),
                (String) row.get("top_risk")
        )).collect(Collectors.toList());

        return PageResponse.of(new PageImpl<>(content, PageRequest.of(page, size), total != null ? total : 0));
    }

    /** A-05: 건물 상세 */
    @Cacheable(value = "buildingDetail", key = "#id")
    public BuildingDetailResponse getBuildingDetail(Long id) {
        Building building = buildingRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

        Map<String, String> nameMap = regionService.getNameMap();
        List<BuildingStat> stats = buildingStatRepository.findAll().stream()
                .filter(s -> s.getBuildingId().equals(id))
                .sorted(Comparator.comparingInt(BuildingStat::getAreaGroup))
                .collect(Collectors.toList());

        LocalDate calculatedAt = stats.stream().map(BuildingStat::getCalculatedAt).findFirst().orElse(null);

        List<BuildingDetailResponse.StatDto> statDtos = stats.stream()
                .map(s -> new BuildingDetailResponse.StatDto(
                        s.getAreaGroup(), areaLabel(s.getAreaGroup()),
                        s.getSaleCount(), s.getSaleAvg(),
                        s.getJeonseCount(), s.getJeonseAvg(),
                        s.getJeonseRatio(), s.getRiskLevel().name()))
                .collect(Collectors.toList());

        return new BuildingDetailResponse(
                building.getId(), building.getName(),
                buildAddress(building, nameMap), building.getBuildYear(),
                statDtos, calculatedAt);
    }

    /** A-06: 월별 추이 */
    @Cacheable(value = "buildingMonthly", key = "#id + ':' + #areaGroup")
    public MonthlyResponse getMonthly(Long id, int areaGroup) {
        if (!buildingRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.BUILDING_NOT_FOUND);
        }
        LocalDate from = LocalDate.now().minusMonths(12).withDayOfMonth(1);

        Map<String, long[]> tradeMap = toYmMap(jdbcTemplate.queryForList("""
                SELECT DATE_FORMAT(deal_date, '%Y-%m') AS ym, COUNT(*) AS cnt, ROUND(AVG(deal_amount)) AS avg
                FROM offi_trade
                WHERE building_id = ? AND area_group = ? AND cancelled = false AND deal_date >= ?
                GROUP BY ym ORDER BY ym
                """, id, areaGroup, from));

        Map<String, long[]> jeonseMap = toYmMap(jdbcTemplate.queryForList("""
                SELECT DATE_FORMAT(deal_date, '%Y-%m') AS ym, COUNT(*) AS cnt, ROUND(AVG(deposit)) AS avg
                FROM offi_rent
                WHERE building_id = ? AND area_group = ? AND monthly_rent = 0
                  AND (contract_type IS NULL OR contract_type != '갱신')
                  AND use_rr_right = false AND deal_date >= ?
                GROUP BY ym ORDER BY ym
                """, id, areaGroup, from));

        List<MonthlyResponse.MonthDto> months = new ArrayList<>();
        YearMonth cursor = YearMonth.now().minusMonths(11);
        for (int i = 0; i < 12; i++, cursor = cursor.plusMonths(1)) {
            String ym = cursor.format(YM);
            long[] t = tradeMap.getOrDefault(ym, new long[]{0, 0});
            long[] j = jeonseMap.getOrDefault(ym, new long[]{0, 0});
            months.add(new MonthlyResponse.MonthDto(ym,
                    t[0] > 0 ? t[1] : null, (int) t[0],
                    j[0] > 0 ? j[1] : null, (int) j[0]));
        }
        return new MonthlyResponse(id, areaGroup, months);
    }

    /** A-07: 매매 내역 (QueryDSL) */
    public PageResponse<TradeItemResponse> getTrades(Long id, Integer areaGroup, boolean includeCancelled, int page, int size) {
        if (!buildingRepository.existsById(id)) throw new BusinessException(ErrorCode.BUILDING_NOT_FOUND);
        return PageResponse.of(buildingQueryRepository.findTrades(id, areaGroup, includeCancelled, PageRequest.of(page, size)));
    }

    /** A-08: 전월세 내역 (QueryDSL) */
    public PageResponse<RentItemResponse> getRents(Long id, Integer areaGroup, String type, int page, int size) {
        if (!buildingRepository.existsById(id)) throw new BusinessException(ErrorCode.BUILDING_NOT_FOUND);
        return PageResponse.of(buildingQueryRepository.findRents(id, areaGroup, type, PageRequest.of(page, size)));
    }

    private String buildAddress(Building b, Map<String, String> nameMap) {
        return "서울 " + nameMap.getOrDefault(b.getLawdCd(), "") + " " + b.getUmdName() + " " + b.getJibun();
    }

    public static String areaLabel(int areaGroup) {
        return switch (areaGroup) {
            case 20 -> "20㎡ 미만";
            case 30 -> "20~30㎡";
            case 40 -> "30~40㎡";
            case 60 -> "40~60㎡";
            default -> "60㎡ 이상";
        };
    }

    private RiskLevel parseRiskLevel(String s) {
        try {
            return RiskLevel.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "riskLevel 값이 올바르지 않습니다: " + s);
        }
    }

    private Map<String, long[]> toYmMap(List<Map<String, Object>> rows) {
        Map<String, long[]> map = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            long cnt = ((Number) row.get("cnt")).longValue();
            long avg = row.get("avg") != null ? ((Number) row.get("avg")).longValue() : 0;
            map.put((String) row.get("ym"), new long[]{cnt, avg});
        }
        return map;
    }
}
