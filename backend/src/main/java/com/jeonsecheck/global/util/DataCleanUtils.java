package com.jeonsecheck.global.util;

import java.time.LocalDate;

public final class DataCleanUtils {

    private DataCleanUtils() {}

    /** 공백 trim 후 빈 문자열이면 null 반환 */
    public static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * "78,000" 형태의 금액 문자열 → Long (만원 단위).
     * null·공백·변환 실패면 null 반환.
     */
    public static Long parseAmount(String value) {
        String cleaned = trimToNull(value);
        if (cleaned == null) return null;
        try {
            return Long.parseLong(cleaned.replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 연·월·일 문자열 → LocalDate.
     * 셋 중 하나라도 null·공백이면 null 반환.
     */
    public static LocalDate parseDate(String year, String month, String day) {
        String y = trimToNull(year);
        String m = trimToNull(month);
        String d = trimToNull(day);
        if (y == null || m == null || d == null) return null;
        try {
            return LocalDate.of(Integer.parseInt(y), Integer.parseInt(m), Integer.parseInt(d));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 지번 정규화: 공백 제거 후 각 세그먼트의 앞 0 제거.
     * "0590-0004" → "590-4", "1654" → "1654"
     */
    public static String normalizeJibun(String jibun) {
        String cleaned = trimToNull(jibun);
        if (cleaned == null) return null;
        cleaned = cleaned.replaceAll("\\s", "");
        String[] parts = cleaned.split("-");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append("-");
            try {
                sb.append(Long.parseLong(parts[i]));
            } catch (NumberFormatException e) {
                sb.append(parts[i]);
            }
        }
        return sb.toString();
    }

    /** 건축년도 문자열 → Integer. null·공백·변환 실패면 null 반환. */
    public static Integer parseInt(String value) {
        String cleaned = trimToNull(value);
        if (cleaned == null) return null;
        try {
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
