package com.jeonsecheck.batch;

import lombok.Getter;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** 수집 Job에 전달되는 파라미터 */
@Getter
public class CollectJobParams {

    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final YearMonth fromYm;
    private final YearMonth toYm;
    /** null이면 서울 25개 구 전체 */
    private final String lawdCd;
    private final LocalDateTime runAt;

    public CollectJobParams(String fromYm, String toYm, String lawdCd, LocalDateTime runAt) {
        this.fromYm = YearMonth.parse(fromYm, YM_FMT);
        this.toYm = YearMonth.parse(toYm, YM_FMT);
        this.lawdCd = lawdCd;
        this.runAt = runAt;
    }

    /** (lawdCd, dealYm) 조합 목록 반환 */
    public List<String[]> combinations(List<String> allLawdCds) {
        List<String> targets = (lawdCd != null) ? List.of(lawdCd) : allLawdCds;
        List<String[]> result = new ArrayList<>();
        YearMonth ym = fromYm;
        while (!ym.isAfter(toYm)) {
            String dealYm = ym.format(YM_FMT);
            for (String cd : targets) {
                result.add(new String[]{cd, dealYm});
            }
            ym = ym.plusMonths(1);
        }
        return result;
    }
}
