package com.jeonsecheck.domain.entity;

import java.math.BigDecimal;

/** 전용면적(㎡) → 면적 구간 상한 값 */
public final class AreaGroup {

    private AreaGroup() {}

    public static int from(BigDecimal area) {
        if (area == null) throw new IllegalArgumentException("면적이 null");
        double d = area.doubleValue();
        if (d < 20) return 20;
        if (d < 30) return 30;
        if (d < 40) return 40;
        if (d < 60) return 60;
        return 999;
    }
}
