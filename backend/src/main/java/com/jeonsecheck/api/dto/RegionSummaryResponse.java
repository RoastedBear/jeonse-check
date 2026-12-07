package com.jeonsecheck.api.dto;

import java.math.BigDecimal;

public record RegionSummaryResponse(
        String lawdCd,
        String sggName,
        BigDecimal avgRatio,
        long riskyCount
) {}
