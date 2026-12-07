package com.jeonsecheck.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RentItemResponse(
        Long id,
        LocalDate dealDate,
        Long deposit,
        Long monthlyRent,
        BigDecimal exclusiveArea,
        int areaGroup,
        int floor,
        String contractType,
        boolean useRrRight
) {}
