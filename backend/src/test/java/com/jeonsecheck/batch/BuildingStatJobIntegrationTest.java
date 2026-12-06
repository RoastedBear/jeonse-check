package com.jeonsecheck.batch;

import com.jeonsecheck.client.PublicApiClient;
import com.jeonsecheck.client.dto.OffiRentResponse;
import com.jeonsecheck.client.dto.OffiTradeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class BuildingStatJobIntegrationTest {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    private Job offiTradeCollectJob;

    @Autowired
    private Job offiRentCollectJob;

    @Autowired
    private Job buildingStatJob;

    @MockBean
    private PublicApiClient apiClient;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM building_stat");
        jdbcTemplate.update("DELETE FROM BATCH_STEP_EXECUTION_CONTEXT");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_EXECUTION_CONTEXT");
        jdbcTemplate.update("DELETE FROM BATCH_STEP_EXECUTION");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_EXECUTION_PARAMS");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_EXECUTION");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_INSTANCE");
        jdbcTemplate.update("DELETE FROM offi_rent");
        jdbcTemplate.update("DELETE FROM offi_trade");
        jdbcTemplate.update("DELETE FROM building WHERE lawd_cd = '11440'");

        // 매매 데이터:
        //   정상 15,000만 → 평균에 포함
        //   해제 거래 16,000만 → 평균에서 제외
        List<OffiTradeResponse.TradeItem> trades = List.of(
                makeTrade("11440", "상암동", "0100", "통계빌딩", "15,000", "29.00", "5", " ", " "),
                makeTrade("11440", "상암동", "0100", "통계빌딩", "16,000", "29.00", "6", "해제", "20251010")
        );

        // 전월세 데이터:
        //   신규 전세 13,000만 → 포함
        //   갱신 전세 1,000만 → 제외
        //   월세 (monthlyRent=50) → 제외
        //   계약갱신요구권 사용 전세 → 제외
        List<OffiRentResponse.RentItem> rents = List.of(
                makeRent("11440", "상암동", "0100", "통계빌딩", "13,000", "0", "29.00", "7", " ", false),
                makeRent("11440", "상암동", "0100", "통계빌딩", "1,000", "0", "29.00", "8", "갱신", false),
                makeRent("11440", "상암동", "0100", "통계빌딩", "2,000", "50", "29.00", "9", " ", false),
                makeRent("11440", "상암동", "0100", "통계빌딩", "5,000", "0", "29.00", "10", " ", true)
        );

        when(apiClient.getAllTrades(anyString(), anyString())).thenReturn(trades);
        when(apiClient.getAllRents(anyString(), anyString())).thenReturn(rents);
    }

    @Test
    void 해제_월세_갱신_계약갱신요구권_제외_후_전세가율_계산() throws Exception {
        // 매매 수집
        jobLauncher.run(offiTradeCollectJob, makeCollectParams("collect-trade"));
        // 전월세 수집
        jobLauncher.run(offiRentCollectJob, makeCollectParams("collect-rent"));
        // 통계 Job
        JobExecution statExec = jobLauncher.run(buildingStatJob, makeStatParams());

        assertThat(statExec.getExitStatus()).isEqualTo(ExitStatus.COMPLETED);

        // building_stat 행 존재 확인 (lawdCd 11440, 29.00㎡ → areaGroup=30)
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM building_stat WHERE area_group = 30");
        assertThat(rows).hasSize(1);

        Map<String, Object> stat = rows.get(0);

        // 매매 평균: 15,000 (해제 16,000 제외)
        assertThat(toLong(stat.get("sale_count"))).isEqualTo(1L);
        assertThat(toLong(stat.get("sale_avg"))).isEqualTo(15000L);

        // 전세 평균: 13,000 (갱신 1,000·월세·갱신요구권 제외)
        assertThat(toLong(stat.get("jeonse_count"))).isEqualTo(1L);
        assertThat(toLong(stat.get("jeonse_avg"))).isEqualTo(13000L);

        // 전세가율: 13000/15000 * 100 = 86.67
        BigDecimal expected = BigDecimal.valueOf(13000)
                .divide(BigDecimal.valueOf(15000), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
        assertThat((BigDecimal) stat.get("jeonse_ratio"))
                .isEqualByComparingTo(expected);

        // 위험 등급: 86.67 >= 80 → DANGER
        assertThat(stat.get("risk_level")).isEqualTo("DANGER");
    }

    @Test
    void 통계_Job_두_번_실행해도_행_중복_없음() throws Exception {
        jobLauncher.run(offiTradeCollectJob, makeCollectParams("collect-trade2"));
        jobLauncher.run(offiRentCollectJob, makeCollectParams("collect-rent2"));

        jobLauncher.run(buildingStatJob, makeStatParams("stat-run-1"));
        int firstCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM building_stat", Integer.class);

        jobLauncher.run(buildingStatJob, makeStatParams("stat-run-2"));
        int secondCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM building_stat", Integer.class);

        assertThat(firstCount).isEqualTo(secondCount);
        assertThat(firstCount).isPositive();
    }

    private JobParameters makeCollectParams(String runAt) {
        return new JobParametersBuilder()
                .addString("fromYm", "202510")
                .addString("toYm", "202510")
                .addString("lawdCd", "11440")
                .addString("runAt", runAt)
                .toJobParameters();
    }

    private JobParameters makeStatParams() {
        return makeStatParams("default");
    }

    private JobParameters makeStatParams(String runId) {
        return new JobParametersBuilder()
                .addString("runAt", LocalDate.now().toString())
                .addString("runId", runId)
                .toJobParameters();
    }

    private OffiTradeResponse.TradeItem makeTrade(String sggCd, String umdNm, String jibun,
            String offiNm, String dealAmount, String area, String floor,
            String cdealType, String cdealDay) {
        OffiTradeResponse.TradeItem item = new OffiTradeResponse.TradeItem();
        item.setSggCd(sggCd);
        item.setUmdNm(umdNm);
        item.setJibun(jibun);
        item.setOffiNm(offiNm);
        item.setDealAmount(dealAmount);
        item.setExcluUseAr(area);
        item.setFloor(floor);
        // 현재 날짜에서 6개월 전 데이터 (12개월 범위 내)
        item.setDealYear("2026");
        item.setDealMonth("06");
        item.setDealDay("01");
        item.setCdealType(cdealType);
        item.setCdealDay(cdealDay);
        item.setBuildYear("2020");
        return item;
    }

    private OffiRentResponse.RentItem makeRent(String sggCd, String umdNm, String jibun,
            String offiNm, String deposit, String monthlyRent, String area, String floor,
            String contractType, boolean useRrRight) {
        OffiRentResponse.RentItem item = new OffiRentResponse.RentItem();
        item.setSggCd(sggCd);
        item.setUmdNm(umdNm);
        item.setJibun(jibun);
        item.setOffiNm(offiNm);
        item.setDeposit(deposit);
        item.setMonthlyRent(monthlyRent);
        item.setExcluUseAr(area);
        item.setFloor(floor);
        item.setDealYear("2026");
        item.setDealMonth("06");
        item.setDealDay("01");
        item.setContractType(contractType);
        item.setBuildYear("2020");
        item.setUseRRRight(useRrRight ? "사용" : " ");
        return item;
    }

    private Long toLong(Object v) {
        if (v == null) return 0L;
        if (v instanceof Long l) return l;
        if (v instanceof Number n) return n.longValue();
        return Long.parseLong(v.toString());
    }
}
