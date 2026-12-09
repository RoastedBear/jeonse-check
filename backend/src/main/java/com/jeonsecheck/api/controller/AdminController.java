package com.jeonsecheck.api.controller;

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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping(value = "/api/admin", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class AdminController {

    private final JobLauncher jobLauncher;
    private final Job offiTradeCollectJob;
    private final Job offiRentCollectJob;
    private final Job buildingStatJob;
    private final CacheEvictService cacheEvictService;

    @Value("${admin.token}")
    private String adminToken;

    @PostMapping("/collect")
    public ResponseEntity<?> collect(
            @RequestHeader(value = "X-ADMIN-TOKEN", required = false) String token,
            @RequestBody CollectRequest request) {

        if (!adminToken.equals(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("code", "UNAUTHORIZED", "message", "토큰이 올바르지 않습니다."));
        }

        Job job = switch (request.job()) {
            case "trade" -> offiTradeCollectJob;
            case "rent" -> offiRentCollectJob;
            case "stat" -> buildingStatJob;
            default -> null;
        };

        if (job == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("code", "INVALID_PARAMETER", "message", "job은 trade, rent, stat 중 하나여야 합니다."));
        }

        try {
            JobParametersBuilder builder = new JobParametersBuilder()
                    .addString("runAt", LocalDateTime.now().toString());
            if (!"stat".equals(request.job())) {
                if (request.fromYm() != null) builder.addString("fromYm", request.fromYm());
                if (request.toYm() != null) builder.addString("toYm", request.toYm());
                if (request.lawdCd() != null && !request.lawdCd().isBlank()) {
                    builder.addString("lawdCd", request.lawdCd());
                }
            }
            JobParameters params = builder.toJobParameters();
            JobExecution exec = jobLauncher.run(job, params);
            if ("stat".equals(request.job()) && ExitStatus.COMPLETED.equals(exec.getExitStatus())) {
                cacheEvictService.evictAll();
            }
            return ResponseEntity.ok(Map.of("message", request.job() + " Job 실행 완료"));
        } catch (Exception e) {
            log.error("수동 수집 실패: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("code", "INTERNAL_ERROR", "message", e.getMessage()));
        }
    }

    record CollectRequest(String job, String fromYm, String toYm, String lawdCd) {}
}
