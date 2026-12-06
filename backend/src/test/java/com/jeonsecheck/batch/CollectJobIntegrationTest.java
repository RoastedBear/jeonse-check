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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class CollectJobIntegrationTest {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    private Job offiTradeCollectJob;

    @Autowired
    private Job offiRentCollectJob;

    @MockBean
    private PublicApiClient apiClient;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        // Spring Batch 메타 테이블 초기화 (JobInstanceAlreadyCompleteException 방지)
        jdbcTemplate.update("DELETE FROM BATCH_STEP_EXECUTION_CONTEXT");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_EXECUTION_CONTEXT");
        jdbcTemplate.update("DELETE FROM BATCH_STEP_EXECUTION");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_EXECUTION_PARAMS");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_EXECUTION");
        jdbcTemplate.update("DELETE FROM BATCH_JOB_INSTANCE");
        jdbcTemplate.update("DELETE FROM offi_rent");
        jdbcTemplate.update("DELETE FROM offi_trade");
        jdbcTemplate.update("DELETE FROM building WHERE lawd_cd = '11440'");

        // 매매 샘플: 상암동 1654, 20.35㎡ (취소선 없음)
        List<OffiTradeResponse.TradeItem> tradeItems = List.of(
                makeTrade("11440", "상암동", "1654", "테스트빌딩", "15,000", "20.35", "5", "2025", "10", "1", " ", " "),
                // 해제 거래
                makeTrade("11440", "상암동", "1654", "테스트빌딩", "16,000", "20.35", "6", "2025", "10", "2", "해제", "20251010")
        );
        // 전월세 샘플: 신규 전세, 갱신 전세, 월세
        List<OffiRentResponse.RentItem> rentItems = List.of(
                makeRent("11440", "상암동", "1654", "테스트빌딩", "13,000", "0", "20.35", "7", "2025", "10", "1", " "),
                makeRent("11440", "상암동", "1654", "테스트빌딩", "12,000", "0", "20.35", "8", "2025", "10", "2", "갱신"),
                makeRent("11440", "상암동", "1654", "테스트빌딩", "1,000", "50", "20.35", "9", "2025", "10", "3", " ")
        );

        when(apiClient.getAllTrades(anyString(), anyString())).thenReturn(tradeItems);
        when(apiClient.getAllRents(anyString(), anyString())).thenReturn(rentItems);
    }

    @Test
    void 매매_수집_멱등성_같은_샘플_두_번_넣어도_행수_동일() throws Exception {
        JobParameters params = makeParams();
        jobLauncher.run(offiTradeCollectJob, params);
        int countAfterFirst = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM offi_trade", Integer.class);

        // runAt을 바꿔서 같은 Job 재실행 허용
        JobParameters params2 = makeParams("2025-10-02T00:00:00");
        jobLauncher.run(offiTradeCollectJob, params2);
        int countAfterSecond = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM offi_trade", Integer.class);

        assertThat(countAfterFirst).isEqualTo(countAfterSecond);
        assertThat(countAfterFirst).isEqualTo(2);
    }

    @Test
    void 해제_거래_cancelled_true로_저장() throws Exception {
        jobLauncher.run(offiTradeCollectJob, makeParams());

        int cancelledCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM offi_trade WHERE cancelled = true", Integer.class);
        assertThat(cancelledCount).isEqualTo(1);
    }

    @Test
    void 전월세_수집_멱등성() throws Exception {
        JobParameters params = makeParams();
        jobLauncher.run(offiRentCollectJob, params);
        int first = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM offi_rent", Integer.class);

        JobParameters params2 = makeParams("2025-10-02T00:00:00");
        jobLauncher.run(offiRentCollectJob, params2);
        int second = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM offi_rent", Integer.class);

        assertThat(first).isEqualTo(second);
        assertThat(first).isEqualTo(3);
    }

    private JobParameters makeParams() {
        return makeParams("2025-10-01T00:00:00");
    }

    private JobParameters makeParams(String runAt) {
        return new JobParametersBuilder()
                .addString("fromYm", "202510")
                .addString("toYm", "202510")
                .addString("lawdCd", "11440")
                .addString("runAt", runAt)
                .toJobParameters();
    }

    private OffiTradeResponse.TradeItem makeTrade(String sggCd, String umdNm, String jibun,
            String offiNm, String dealAmount, String area, String floor,
            String year, String month, String day, String cdealType, String cdealDay) {
        OffiTradeResponse.TradeItem item = new OffiTradeResponse.TradeItem();
        item.setSggCd(sggCd);
        item.setUmdNm(umdNm);
        item.setJibun(jibun);
        item.setOffiNm(offiNm);
        item.setDealAmount(dealAmount);
        item.setExcluUseAr(area);
        item.setFloor(floor);
        item.setDealYear(year);
        item.setDealMonth(month);
        item.setDealDay(day);
        item.setCdealType(cdealType);
        item.setCdealDay(cdealDay);
        item.setBuildYear("2020");
        return item;
    }

    private OffiRentResponse.RentItem makeRent(String sggCd, String umdNm, String jibun,
            String offiNm, String deposit, String monthlyRent, String area, String floor,
            String year, String month, String day, String contractType) {
        OffiRentResponse.RentItem item = new OffiRentResponse.RentItem();
        item.setSggCd(sggCd);
        item.setUmdNm(umdNm);
        item.setJibun(jibun);
        item.setOffiNm(offiNm);
        item.setDeposit(deposit);
        item.setMonthlyRent(monthlyRent);
        item.setExcluUseAr(area);
        item.setFloor(floor);
        item.setDealYear(year);
        item.setDealMonth(month);
        item.setDealDay(day);
        item.setContractType(contractType);
        item.setBuildYear("2020");
        item.setUseRRRight(" ");
        return item;
    }
}
