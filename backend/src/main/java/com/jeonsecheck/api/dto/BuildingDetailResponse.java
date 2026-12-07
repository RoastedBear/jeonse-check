package com.jeonsecheck.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BuildingDetailResponse(
        Long id,
        String name,
        String address,
        Integer buildYear,
        List<StatDto> stats,
        LocalDate calculatedAt
) {
    public record StatDto(
            int areaGroup,
            String areaLabel,
            int saleCount,
            Long saleAvg,
            int jeonseCount,
            Long jeonseAvg,
            BigDecimal jeonseRatio,
            String riskLevel
    ) {}
}
