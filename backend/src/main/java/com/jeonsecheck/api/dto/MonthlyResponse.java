package com.jeonsecheck.api.dto;

import java.util.List;

public record MonthlyResponse(
        Long buildingId,
        int areaGroup,
        List<MonthDto> months
) {
    public record MonthDto(
            String ym,
            Long saleAvg,
            int saleCount,
            Long jeonseAvg,
            int jeonseCount
    ) {}
}
