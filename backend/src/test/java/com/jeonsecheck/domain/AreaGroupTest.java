package com.jeonsecheck.domain;

import com.jeonsecheck.domain.entity.AreaGroup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AreaGroupTest {

    @Test
    void 면적_19_99_구간20() {
        assertThat(AreaGroup.from(new BigDecimal("19.99"))).isEqualTo(20);
    }

    @Test
    void 면적_20_구간30() {
        assertThat(AreaGroup.from(new BigDecimal("20"))).isEqualTo(30);
    }

    @Test
    void 면적_29_99_구간30() {
        assertThat(AreaGroup.from(new BigDecimal("29.99"))).isEqualTo(30);
    }

    @Test
    void 면적_30_구간40() {
        assertThat(AreaGroup.from(new BigDecimal("30"))).isEqualTo(40);
    }

    @Test
    void 면적_60_구간999() {
        assertThat(AreaGroup.from(new BigDecimal("60"))).isEqualTo(999);
    }

    @Test
    void 면적_60_01_구간999() {
        assertThat(AreaGroup.from(new BigDecimal("60.01"))).isEqualTo(999);
    }
}
