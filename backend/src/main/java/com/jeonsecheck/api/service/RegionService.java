package com.jeonsecheck.api.service;

import com.jeonsecheck.api.dto.RegionSummaryResponse;
import com.jeonsecheck.domain.repository.RegionRepository;
import com.jeonsecheck.global.exception.BusinessException;
import com.jeonsecheck.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RegionService {

    private final RegionRepository regionRepository;
    private final JdbcTemplate jdbcTemplate;

    @Cacheable(value = "regions", key = "'all'")
    public List<RegionSummaryResponse> getRegionSummaries() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT r.lawd_cd, r.sgg_name,
                       ROUND(AVG(bs.jeonse_ratio), 2)                                            AS avg_ratio,
                       COUNT(DISTINCT CASE WHEN bs.risk_level IN ('DANGER','CAUTION') THEN b.id END) AS risky_count
                FROM region r
                LEFT JOIN building b ON b.lawd_cd = r.lawd_cd
                LEFT JOIN building_stat bs ON bs.building_id = b.id
                GROUP BY r.lawd_cd, r.sgg_name
                ORDER BY r.sgg_name
                """);

        return rows.stream().map(row -> new RegionSummaryResponse(
                (String) row.get("lawd_cd"),
                (String) row.get("sgg_name"),
                row.get("avg_ratio") != null ? (BigDecimal) row.get("avg_ratio") : null,
                row.get("risky_count") != null ? ((Number) row.get("risky_count")).longValue() : 0L
        )).collect(Collectors.toList());
    }

    public void validateLawdCd(String lawdCd) {
        if (!regionRepository.existsById(lawdCd)) {
            throw new BusinessException(ErrorCode.REGION_NOT_FOUND);
        }
    }

    public Map<String, String> getNameMap() {
        return regionRepository.findAll().stream()
                .collect(Collectors.toMap(r -> r.getLawdCd(), r -> r.getSggName()));
    }
}
