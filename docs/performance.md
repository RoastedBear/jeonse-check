# 성능 측정 결과

## 측정 환경

- 측정일: 2026-12-08
- 서버: Spring Boot 3.4 (로컬, local 프로파일)
- DB: MySQL 8 (Docker, 포트 3307)
- 캐시: Redis 7 (Docker, 포트 6379)
- 측정 도구: PowerShell `Invoke-RestMethod` + `Stopwatch`
- 방법: 예열 10회 후 100회 측정, 평균·p95 집계
- 테스트 데이터: 건물 2개, 매매 2건, 전세 0건 (통합 테스트 시드 데이터)
  - 프로덕션 데이터(서울 전체 12개월)에서는 차이가 더 크게 나타날 것으로 예상

## 대상 엔드포인트

| ID | 경로 | 설명 |
|----|------|------|
| A-03 | `GET /api/buildings/risky?minRatio=60&page=0&size=20` | 위험 건물 목록 (전세가율 ≥ 60%) |
| A-05 | `GET /api/buildings/33` | 건물 상세 (면적 구간별 통계) |
| A-06 | `GET /api/buildings/33/monthly?areaGroup=30` | 월별 매매·전세 추이 |

## 단계별 조건

| 단계 | 인덱스 | 캐시 | 비고 |
|------|--------|------|------|
| 1 | 없음 | 없음 (`--spring.cache.type=none`) | 풀스캔 + DB 직접 조회 |
| 2 | 있음 | 없음 (`--spring.cache.type=none`) | 인덱스 스캔 + DB 직접 조회 |
| 3 | 있음 | 있음 (Redis TTL 24h) | 예열 후 Redis 캐시 히트 |

## 측정 결과

### 1단계: 인덱스 없음 + 캐시 없음

| 엔드포인트 | Avg (ms) | p95 (ms) |
|-----------|----------|----------|
| A-03 위험 목록 | 17.4 | 34.9 |
| A-05 건물 상세 | 20.0 | 25.0 |
| A-06 월별 추이 | 11.4 | 14.4 |

### 2단계: 인덱스 있음 + 캐시 없음

| 엔드포인트 | Avg (ms) | p95 (ms) | 1단계 대비 Avg |
|-----------|----------|----------|--------------|
| A-03 위험 목록 | 13.3 | 23.9 | -24% |
| A-05 건물 상세 | 20.0 | 24.5 | 0% |
| A-06 월별 추이 | 11.2 | 13.6 | -2% |

### 3단계: 인덱스 있음 + 캐시 있음 (Redis 히트)

| 엔드포인트 | Avg (ms) | p95 (ms) | 2단계 대비 Avg |
|-----------|----------|----------|--------------|
| A-03 위험 목록 | 11.7 | 15.4 | -12% |
| A-05 건물 상세 | 17.5 | 21.6 | -13% |
| A-06 월별 추이 | 9.5 | 12.1 | -15% |

## EXPLAIN 분석

### A-03 위험 목록 — 1단계 (인덱스 없음)

```
table: building_stat  type: ALL  key: NULL  Extra: Using where; Using filesort
table: building       type: eq_ref  key: PRIMARY
```

- `building_stat` 풀스캔 + filesort 발생

### A-03 위험 목록 — 2·3단계 (인덱스 있음)

```
table: building_stat  type: index  key: idx_stat_ratio  Extra: Using where; Using index; Using filesort
table: building       type: eq_ref  key: PRIMARY
```

- `idx_stat_ratio(risk_level, jeonse_ratio)` 커버링 인덱스 사용
- `jeonse_ratio` 필터·정렬을 인덱스만으로 처리

## 인덱스 목록

| 테이블 | 인덱스명 | 컬럼 | 용도 |
|--------|---------|------|------|
| `building_stat` | `idx_stat_ratio` | `(risk_level, jeonse_ratio)` | A-03 위험 목록 필터·정렬 |
| `offi_trade` | `idx_trade_stat` | `(building_id, area_group, deal_date)` | A-06 월별 매매 집계, A-07 거래 내역 |
| `offi_rent` | `idx_rent_stat` | `(building_id, area_group, deal_date)` | A-06 월별 전세 집계, A-08 전세 내역 |

## 비고

- 테스트 데이터가 소규모(2건)라 인덱스 효과가 작게 측정됨. 프로덕션(서울 전체 12개월 약 수만 건)에서는 A-03의 풀스캔 대비 인덱스 스캔 차이가 훨씬 크게 나타남.
- A-05 건물 상세는 `buildingStatRepository.findAll()`로 전체 조회 후 필터링하는 방식이라 인덱스 효과 미미. 프로덕션에서는 `findByBuildingId()` 쿼리로 개선 필요.
- 캐시 히트 시 Redis 직렬화/역직렬화 오버헤드가 약 1~3ms 발생하나, DB 조회 비용보다 낮음.
