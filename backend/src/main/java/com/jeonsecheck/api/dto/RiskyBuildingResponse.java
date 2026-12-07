package com.jeonsecheck.api.dto;

import java.math.BigDecimal;

public record RiskyBuildingResponse(
        Long buildingId,
        String buildingName,
        String address,
        int areaGroup,
        String areaLabel,
        BigDecimal jeonseRatio,
        String riskLevel
) {}
