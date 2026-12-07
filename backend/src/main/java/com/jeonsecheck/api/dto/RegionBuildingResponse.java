package com.jeonsecheck.api.dto;

import java.math.BigDecimal;

public record RegionBuildingResponse(
        Long id,
        String name,
        String address,
        BigDecimal maxRatio,
        String riskLevel
) {}
