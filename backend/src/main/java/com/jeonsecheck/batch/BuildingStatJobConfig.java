package com.jeonsecheck.batch;

import com.jeonsecheck.domain.entity.BuildingStat;
import com.jeonsecheck.domain.entity.RiskLevel;
import com.jeonsecheck.domain.repository.BuildingRepository;
import com.jeonsecheck.domain.repository.BuildingStatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class BuildingStatJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final JdbcTemplate jdbcTemplate;
    private final BuildingStatRepository buildingStatRepository;
    private final BuildingRepository buildingRepository;

    @Bean
    public Job buildingStatJob() {
        return new JobBuilder("buildingStatJob", jobRepository)
                .start(buildingStatStep())
                .build();
    }

    @Bean
    public Step buildingStatStep() {
        return new StepBuilder("buildingStatStep", jobRepository)
                .tasklet(buildingStatTasklet(), transactionManager)
                .build();
    }

    @Bean
    public Tasklet buildingStatTasklet() {
        return (contribution, chunkContext) -> {
            LocalDate baseDate = LocalDate.now();
            LocalDate from = baseDate.minusMonths(12);

            buildingStatRepository.deleteAll();

            // 매매 집계: 해제 제외
            List<Map<String, Object>> saleRows = jdbcTemplate.queryForList("""
                    SELECT building_id, area_group,
                           COUNT(*) AS cnt,
                           ROUND(AVG(deal_amount)) AS avg_amount
                    FROM offi_trade
                    WHERE cancelled = false
                      AND deal_date >= ?
                    GROUP BY building_id, area_group
                    """, from);

            // 전세 집계: 월세 제외(monthly_rent=0), 갱신 제외, 계약갱신요구권 제외
            List<Map<String, Object>> jeonseRows = jdbcTemplate.queryForList("""
                    SELECT building_id, area_group,
                           COUNT(*) AS cnt,
                           ROUND(AVG(deposit)) AS avg_deposit
                    FROM offi_rent
                    WHERE monthly_rent = 0
                      AND (contract_type IS NULL OR contract_type != '갱신')
                      AND use_rr_right = false
                      AND deal_date >= ?
                    GROUP BY building_id, area_group
                    """, from);

            Map<String, long[]> saleMap = new HashMap<>();
            for (Map<String, Object> row : saleRows) {
                Long bId = toLong(row.get("building_id"));
                int ag = toInt(row.get("area_group"));
                long cnt = toLong(row.get("cnt"));
                long avg = row.get("avg_amount") != null ? toLong(row.get("avg_amount")) : 0L;
                saleMap.put(bId + "_" + ag, new long[]{cnt, avg});
            }

            Map<String, long[]> jeonseMap = new HashMap<>();
            for (Map<String, Object> row : jeonseRows) {
                Long bId = toLong(row.get("building_id"));
                int ag = toInt(row.get("area_group"));
                long cnt = toLong(row.get("cnt"));
                long avg = row.get("avg_deposit") != null ? toLong(row.get("avg_deposit")) : 0L;
                jeonseMap.put(bId + "_" + ag, new long[]{cnt, avg});
            }

            Set<String> allKeys = new HashSet<>(saleMap.keySet());
            allKeys.addAll(jeonseMap.keySet());

            List<BuildingStat> stats = allKeys.stream().map(key -> {
                String[] parts = key.split("_");
                Long bId = Long.parseLong(parts[0]);
                int ag = Integer.parseInt(parts[1]);

                long[] sale = saleMap.getOrDefault(key, new long[]{0, 0});
                long[] jeonse = jeonseMap.getOrDefault(key, new long[]{0, 0});

                BigDecimal ratio = null;
                if (sale[0] > 0 && jeonse[0] > 0 && sale[1] > 0) {
                    ratio = BigDecimal.valueOf(jeonse[1])
                            .divide(BigDecimal.valueOf(sale[1]), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .setScale(2, RoundingMode.HALF_UP);
                }

                return BuildingStat.create(
                        bId, ag,
                        (int) sale[0], sale[0] > 0 ? sale[1] : null,
                        (int) jeonse[0], jeonse[0] > 0 ? jeonse[1] : null,
                        ratio, baseDate);
            }).toList();

            buildingStatRepository.saveAll(stats);

            updateBuildingNames();
            logStats(stats, baseDate);

            return RepeatStatus.FINISHED;
        };
    }

    /** offi_trade와 offi_rent에 저장된 offi_nm을 집계해 가장 자주 나온 이름으로 building.name 갱신 */
    private void updateBuildingNames() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT building_id, offi_nm, SUM(cnt) AS total
                FROM (
                    SELECT building_id, offi_nm, COUNT(*) AS cnt
                    FROM offi_trade WHERE offi_nm IS NOT NULL
                    GROUP BY building_id, offi_nm
                    UNION ALL
                    SELECT building_id, offi_nm, COUNT(*) AS cnt
                    FROM offi_rent WHERE offi_nm IS NOT NULL
                    GROUP BY building_id, offi_nm
                ) combined
                GROUP BY building_id, offi_nm
                ORDER BY building_id, total DESC
                """);

        Map<Long, String> bestNames = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Long bId = toLong(row.get("building_id"));
            String name = (String) row.get("offi_nm");
            bestNames.putIfAbsent(bId, name); // 첫 번째(최다 빈도)만 저장
        }

        bestNames.forEach((bId, name) ->
                buildingRepository.findById(bId).ifPresent(b -> {
                    b.updateName(name);
                    buildingRepository.save(b);
                }));
    }

    private void logStats(List<BuildingStat> stats, LocalDate baseDate) {
        Map<RiskLevel, Long> byLevel = stats.stream()
                .collect(Collectors.groupingBy(BuildingStat::getRiskLevel, Collectors.counting()));

        long total = stats.size();
        long unknown = byLevel.getOrDefault(RiskLevel.UNKNOWN, 0L);
        double unknownPct = total > 0 ? unknown * 100.0 / total : 0;

        log.info("통계 계산 완료 baseDate={} 총건물구간={} SAFE={} NORMAL={} CAUTION={} DANGER={} UNKNOWN={} ({}%)",
                baseDate, total,
                byLevel.getOrDefault(RiskLevel.SAFE, 0L),
                byLevel.getOrDefault(RiskLevel.NORMAL, 0L),
                byLevel.getOrDefault(RiskLevel.CAUTION, 0L),
                byLevel.getOrDefault(RiskLevel.DANGER, 0L),
                unknown, String.format("%.1f", unknownPct));
    }

    private Long toLong(Object v) {
        if (v == null) return 0L;
        if (v instanceof Long l) return l;
        if (v instanceof Number n) return n.longValue();
        return Long.parseLong(v.toString());
    }

    private int toInt(Object v) {
        return toLong(v).intValue();
    }
}
