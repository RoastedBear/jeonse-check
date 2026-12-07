package com.jeonsecheck.batch;

import com.jeonsecheck.global.cache.CacheEvictService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
@RequiredArgsConstructor
public class CollectScheduler {

    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final JobLauncher jobLauncher;
    private final Job offiTradeCollectJob;
    private final Job offiRentCollectJob;
    private final Job buildingStatJob;
    private final CacheEvictService cacheEvictService;

    @Value("${batch.schedule.enabled:false}")
    private boolean scheduleEnabled;

    /** 매일 03:00 매매 수집 (최근 3개월) */
    @Scheduled(cron = "0 0 3 * * *")
    public void scheduleTrade() {
        if (!scheduleEnabled) return;
        runJob(offiTradeCollectJob, "trade-schedule");
    }

    /** 매일 03:30 전월세 수집 (최근 3개월) → 성공 시 통계 Job 연이어 실행 */
    @Scheduled(cron = "0 30 3 * * *")
    public void scheduleRent() {
        if (!scheduleEnabled) return;
        ExitStatus rentExit = runJob(offiRentCollectJob, "rent-schedule");
        if (ExitStatus.COMPLETED.equals(rentExit)) {
            runStatJob();
        }
    }

    public void runStatJob() {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addString("runAt", LocalDate.now().toString())
                    .toJobParameters();
            JobExecution exec = jobLauncher.run(buildingStatJob, params);
            if (ExitStatus.COMPLETED.equals(exec.getExitStatus())) {
                cacheEvictService.evictAll();
            }
        } catch (Exception e) {
            log.error("통계 Job 실패 사유={}", e.getMessage());
        }
    }

    private ExitStatus runJob(Job job, String trigger) {
        LocalDate today = LocalDate.now();
        String toYm = today.format(YM_FMT);
        String fromYm = today.minusMonths(2).format(YM_FMT);
        try {
            JobParameters params = new JobParametersBuilder()
                    .addString("fromYm", fromYm)
                    .addString("toYm", toYm)
                    .addString("runAt", today.toString())
                    .addString("trigger", trigger)
                    .toJobParameters();
            JobExecution exec = jobLauncher.run(job, params);
            return exec.getExitStatus();
        } catch (Exception e) {
            log.error("스케줄 수집 실패 job={} 사유={}", job.getName(), e.getMessage());
            return ExitStatus.FAILED;
        }
    }
}
