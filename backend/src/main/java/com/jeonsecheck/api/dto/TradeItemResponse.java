package com.jeonsecheck.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TradeItemResponse(
        Long id,
        LocalDate dealDate,
        Long dealAmount,
        BigDecimal exclusiveArea,
        int areaGroup,
        int floor,
        String dealingType,
        boolean cancelled,
        LocalDate cancelDate
) {}
