package com.jeonsecheck.global.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DataCleanUtilsTest {

    // ── trimToNull ──────────────────────────────────────────

    @Test
    void trimToNull_공백한칸_null반환() {
        assertThat(DataCleanUtils.trimToNull(" ")).isNull();
    }

    @Test
    void trimToNull_빈문자열_null반환() {
        assertThat(DataCleanUtils.trimToNull("")).isNull();
    }

    @Test
    void trimToNull_null_null반환() {
        assertThat(DataCleanUtils.trimToNull(null)).isNull();
    }

    @Test
    void trimToNull_앞뒤공백_제거() {
        assertThat(DataCleanUtils.trimToNull("  hello  ")).isEqualTo("hello");
    }

    // ── parseAmount ─────────────────────────────────────────

    @Test
    void parseAmount_쉼표금액_변환() {
        assertThat(DataCleanUtils.parseAmount("78,000")).isEqualTo(78000L);
    }

    @Test
    void parseAmount_단순숫자_변환() {
        assertThat(DataCleanUtils.parseAmount("12800")).isEqualTo(12800L);
    }

    @Test
    void parseAmount_공백한칸_null반환() {
        assertThat(DataCleanUtils.parseAmount(" ")).isNull();
    }

    @Test
    void parseAmount_null_null반환() {
        assertThat(DataCleanUtils.parseAmount(null)).isNull();
    }

    // ── parseDate ───────────────────────────────────────────

    @Test
    void parseDate_정상_변환() {
        assertThat(DataCleanUtils.parseDate("2025", "10", "29"))
                .isEqualTo(LocalDate.of(2025, 10, 29));
    }

    @Test
    void parseDate_연도_null이면_null() {
        assertThat(DataCleanUtils.parseDate(null, "10", "29")).isNull();
    }

    @Test
    void parseDate_월_공백이면_null() {
        assertThat(DataCleanUtils.parseDate("2025", " ", "29")).isNull();
    }

    // ── normalizeJibun ──────────────────────────────────────

    @Test
    void normalizeJibun_단순숫자_그대로() {
        assertThat(DataCleanUtils.normalizeJibun("1654")).isEqualTo("1654");
    }

    @Test
    void normalizeJibun_이미정규화된_지번_그대로() {
        assertThat(DataCleanUtils.normalizeJibun("590-4")).isEqualTo("590-4");
    }

    @Test
    void normalizeJibun_앞zeros_제거() {
        assertThat(DataCleanUtils.normalizeJibun("0590-0004")).isEqualTo("590-4");
    }

    @Test
    void normalizeJibun_null_null반환() {
        assertThat(DataCleanUtils.normalizeJibun(null)).isNull();
    }

    @Test
    void normalizeJibun_공백포함_제거() {
        assertThat(DataCleanUtils.normalizeJibun(" 56-117 ")).isEqualTo("56-117");
    }

    // ── parseInt ────────────────────────────────────────────

    @Test
    void parseInt_정상_변환() {
        assertThat(DataCleanUtils.parseInt("2007")).isEqualTo(2007);
    }

    @Test
    void parseInt_공백_null반환() {
        assertThat(DataCleanUtils.parseInt(" ")).isNull();
    }
}
