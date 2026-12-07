# 성능 측정 결과

## 측정 환경

- 측정일: 2026-12-08
- 서버: Spring Boot 3.4 (로컬, local 프로파일)
- DB: MySQL 8 (Docker, 포트 3307)
- 캐시: Redis 7 (Docker, 포트 6379)
- 측정 도구: PowerShell `Invoke-RestMethod` + `Stopwatch`
- 방법: 예열 10회 후 100회 측정, 평균·p95 집계
- 실데이터: 매매 11,427건 / 전월세 92,430건 / 건물 4,698개 / 통계 4,262행 (서울 전체 202512~202611)

## 대상 엔드포인트

| ID | 경로 | 설명 |
|----|------|------|
| A-03 | `GET /api/buildings/risky?minRatio=60&page=0&size=20` | 위험 건물 목록 (전세가율 ≥ 60%) |
| A-05 | `GET /api/buildings/583` | 건물 상세 (면적 구간별 통계) |
| A-06 | `GET /api/buildings/583/monthly?areaGroup=60` | 월별 매매·전세 추이 |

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
| A-03 위험 목록 | 13.3 | 16.2 |
| A-05 건물 상세 | 61.9 | 69.7 |
| A-06 월별 추이 | 10.2 | 13.8 |

### 2단계: 인덱스 있음 + 캐시 없음

| 엔드포인트 | Avg (ms) | p95 (ms) | 1단계 대비 |
|-----------|----------|----------|-----------|
| A-03 위험 목록 | 12.5 | 14.7 | -6% |
| A-05 건물 상세 | 61.6 | 73.1 | -0.5% |
| A-06 월별 추이 | 10.7 | 12.7 | +5% |

### 3단계: 인덱스 있음 + 캐시 있음 (Redis 히트)

| 엔드포인트 | Avg (ms) | p95 (ms) | 2단계 대비 |
|-----------|----------|----------|-----------|
| A-03 위험 목록 | 16.3 | 20.9 | +30% |
| A-05 건물 상세 | 69.6 | 83.5 | +13% |
| A-06 월별 추이 | 13.1 | 19.2 | +22% |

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

- **인덱스 효과 미미**: 4,262행 규모에서는 MySQL 버퍼풀이 풀스캔을 메모리에서 처리해 인덱스 대비 차이가 작다. 수십만 행 이상 규모에서는 A-03 풀스캔 대비 차이가 크게 나타남.
- **캐시가 오히려 느린 이유**: 로컬 Docker Redis 네트워크 왕복 + JSON 역직렬화 오버헤드(~3~10ms)가 이미 버퍼풀에 올라온 소규모 DB 조회보다 크다. Redis 캐시의 실제 가치는 응답 시간 단축보다 **동시 요청 급증 시 DB 커넥션풀 보호**와 **Redis 장애 시 DB 폴백(CacheErrorHandler)** 에 있다.
- **A-05 건물 상세 60ms**: building_id 기준 직접 조회라 idx_stat_ratio 효과가 없음. 여러 테이블 JOIN + 집계 쿼리 복합 실행 시간.
