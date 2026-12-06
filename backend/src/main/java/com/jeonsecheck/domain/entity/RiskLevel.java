package com.jeonsecheck.domain.entity;

import java.math.BigDecimal;

public enum RiskLevel {
    SAFE, NORMAL, CAUTION, DANGER, UNKNOWN;

    public static RiskLevel of(BigDecimal ratio) {
        if (ratio == null) return UNKNOWN;
        double d = ratio.doubleValue();
        if (d < 60) return SAFE;
        if (d < 70) return NORMAL;
        if (d < 80) return CAUTION;
        return DANGER;
    }
}
