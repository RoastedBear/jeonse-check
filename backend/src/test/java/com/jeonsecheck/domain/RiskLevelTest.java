package com.jeonsecheck.domain;

import com.jeonsecheck.domain.entity.RiskLevel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RiskLevelTest {

    @Test
    void 비율_59_99_SAFE() {
        assertThat(RiskLevel.of(new BigDecimal("59.99"))).isEqualTo(RiskLevel.SAFE);
    }

    @Test
    void 비율_60_NORMAL() {
        assertThat(RiskLevel.of(new BigDecimal("60"))).isEqualTo(RiskLevel.NORMAL);
    }

    @Test
    void 비율_69_99_NORMAL() {
        assertThat(RiskLevel.of(new BigDecimal("69.99"))).isEqualTo(RiskLevel.NORMAL);
    }

    @Test
    void 비율_70_CAUTION() {
        assertThat(RiskLevel.of(new BigDecimal("70"))).isEqualTo(RiskLevel.CAUTION);
    }

    @Test
    void 비율_80_DANGER() {
        assertThat(RiskLevel.of(new BigDecimal("80"))).isEqualTo(RiskLevel.DANGER);
    }

    @Test
    void 비율_105_DANGER() {
        assertThat(RiskLevel.of(new BigDecimal("105"))).isEqualTo(RiskLevel.DANGER);
    }

    @Test
    void 비율_null_UNKNOWN() {
        assertThat(RiskLevel.of(null)).isEqualTo(RiskLevel.UNKNOWN);
    }
}
