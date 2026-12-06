package com.jeonsecheck.batch;

import com.jeonsecheck.client.PublicApiClient;
import com.jeonsecheck.client.dto.OffiTradeResponse;
import com.jeonsecheck.domain.entity.AreaGroup;
import com.jeonsecheck.domain.repository.RegionRepository;
import com.jeonsecheck.global.exception.PublicApiAuthException;
import com.jeonsecheck.global.exception.PublicApiLimitException;
import com.jeonsecheck.global.util.DataCleanUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class OffiTradeCollectJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final PublicApiClient apiClient;
    private final RegionRepository regionRepository;
    private final BuildingUpsertHelper buildingHelper;
    private final JdbcTemplate jdbcTemplate;

    @Bean
    public Job offiTradeCollectJob() {
        return new JobBuilder("offiTradeCollectJob", jobRepository)
                .start(offiTradeCollectStep())
                .build();
    }

    @Bean
    public Step offiTradeCollectStep() {
        return new StepBuilder("offiTradeCollectStep", jobRepository)
                .tasklet(offiTradeCollectTasklet(null, null, null, null), transactionManager)
                .build();
    }

    @Bean
    @StepScope
    public Tasklet offiTradeCollectTasklet(
            @Value("#{jobParameters['fromYm']}") String fromYm,
            @Value("#{jobParameters['toYm']}") String toYm,
            @Value("#{jobParameters['lawdCd']}") String lawdCd,
            @Value("#{jobParameters['runAt']}") String runAt) {

        return (contribution, chunkContext) -> {
            CollectJobParams params = new CollectJobParams(fromYm, toYm, lawdCd, LocalDateTime.now());
            List<String> allLawdCds = regionRepository.findAll().stream()
                    .map(r -> r.getLawdCd()).toList();
            List<String[]> combinations = params.combinations(allLawdCds);

            int totalSaved = 0;
            int totalSkipped = 0;

            buildingHelper.clearCache();

            for (String[] combo : combinations) {
                String cd = combo[0];
                String ym = combo[1];
                try {
                    List<OffiTradeResponse.TradeItem> items = apiClient.getAllTrades(cd, ym);
                    int saved = upsertTrades(items);
                    totalSaved += saved;
                    log.debug("매매 저장 lawdCd={} ym={} 건수={}", cd, ym, saved);
                } catch (PublicApiAuthException | PublicApiLimitException e) {
                    log.error("매매 수집 중단: {}", e.getMessage());
                    throw e;
                } catch (Exception e) {
                    log.warn("매매 수집 건너뜀 lawdCd={} ym={} 사유={}", cd, ym, e.getMessage());
                    totalSkipped++;
                }
            }

            log.info("매매 수집 완료 총저장={} 건너뜀={}", totalSaved, totalSkipped);
            return RepeatStatus.FINISHED;
        };
    }

    private int upsertTrades(List<OffiTradeResponse.TradeItem> items) {
        String sql = """
                INSERT INTO offi_trade
                  (building_id, deal_date, deal_amount, exclusive_area, area_group, floor,
                   offi_nm, dealing_type, cancelled, cancel_date, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                ON DUPLICATE KEY UPDATE
                  offi_nm     = VALUES(offi_nm),
                  cancelled   = VALUES(cancelled),
                  cancel_date = VALUES(cancel_date),
                  updated_at  = NOW()
                """;

        int count = 0;
        for (OffiTradeResponse.TradeItem item : items) {
            try {
                String lawdCd = DataCleanUtils.trimToNull(item.getSggCd());
                String umdName = DataCleanUtils.trimToNull(item.getUmdNm());
                String jibun = DataCleanUtils.normalizeJibun(item.getJibun());
                Long dealAmount = DataCleanUtils.parseAmount(item.getDealAmount());
                BigDecimal area = new BigDecimal(DataCleanUtils.trimToNull(item.getExcluUseAr()));
                LocalDate dealDate = DataCleanUtils.parseDate(
                        item.getDealYear(), item.getDealMonth(), item.getDealDay());

                if (lawdCd == null || umdName == null || jibun == null
                        || dealAmount == null || dealDate == null) {
                    log.warn("매매 필수값 누락 건너뜀: {}", item.getJibun());
                    continue;
                }

                Integer floor = DataCleanUtils.parseInt(item.getFloor());
                int floorVal = floor != null ? floor : 0;
                boolean cancelled = DataCleanUtils.trimToNull(item.getCdealType()) != null;
                LocalDate cancelDate = cancelled
                        ? DataCleanUtils.parseDate(null, null, DataCleanUtils.trimToNull(item.getCdealDay()))
                        : null;
                String dealingType = DataCleanUtils.trimToNull(item.getDealingGbn());
                Integer buildYear = DataCleanUtils.parseInt(item.getBuildYear());
                String name = DataCleanUtils.trimToNull(item.getOffiNm());

                Long buildingId = buildingHelper.findOrCreate(lawdCd, umdName, jibun, name, buildYear);

                jdbcTemplate.update(sql,
                        buildingId, dealDate, dealAmount, area, AreaGroup.from(area),
                        floorVal, name, dealingType, cancelled, cancelDate);
                count++;
            } catch (Exception e) {
                log.warn("매매 행 처리 실패 건너뜀: {}", e.getMessage());
            }
        }
        return count;
    }
}
