# 오피스텔 전세가율 서비스

서울 오피스텔 매매·전세 실거래(국토교통부 공공 API)를 매일 수집해, 건물·면적 구간별 **전세가율**과 깡통전세 위험 등급을 보여주는 웹 서비스.

> **배포 주소:** http://129.154.62.142

![메인 화면](docs/images/main.png)

| 검색 결과 | 건물 상세 |
|----------|---------|
| ![검색 결과](docs/images/search.png) | ![건물 상세](docs/images/detail.png) |

---

## 왜 만들었나

전세사기 피해 주택 중 오피스텔이 약 21%, 피해자의 약 75%가 20~30대다([출처](docs/design.md#13-왜-오피스텔인가)).
가장 흔한 수법은 무자본 갭투기로, 전세가가 매매가에 가까운 집에서 일어난다.
사회초년생이 계약 전에 스스로 위험을 확인할 수 있도록, 건물·면적 구간별 전세가율을 쉽게 보여주는 도구를 만들었다.

오피스텔을 고른 이유는 매매와 전세가 같은 호실 단위로 거래돼 전세가율 계산이 가능한 유형이기 때문이다.
다세대는 매매가 드물고, 다가구는 건물 통째로 매매된다.

---

## 아키텍처

```mermaid
graph TD
    Browser -->|HTTP| Nginx

    subgraph Oracle Cloud Ampere A1
        Nginx -->|/api proxy_pass| Backend[Spring Boot :8080]
        Nginx -->|/ static files| FrontendFiles[React 빌드 결과물\nnginx:1.27-alpine]
        Backend --> MySQL[(MySQL 8)]
        Backend --> Redis[(Redis 7)]
    end

    Backend -->|수집 Batch| PublicAPI[국토교통부 공공 API]
    Git -->|git clone + docker compose up --build| OracleCloud[Oracle Cloud Ampere A1\nARM64 · Ubuntu 22.04]
```

---

## 기술 스택

| 영역 | 기술 |
|------|------|
| Backend | Java 17, Spring Boot 3.4, Spring Batch, Spring Data JPA, QueryDSL 5, JdbcTemplate |
| DB / Cache | MySQL 8, Spring Data Redis (TTL 24h, JSON 직렬화) |
| API 수집 | RestClient, Jackson XML, 재시도(1·2·4초), 인증 오류 즉시 중단 |
| Frontend | React 19, TypeScript, Vite, TanStack Query, Recharts, Tailwind CSS v4 |
| Infra | Docker Compose, Nginx, Oracle Cloud Ampere A1(ARM64, Ubuntu 22.04), 서버에서 직접 빌드 |

---

## 문제 해결 사례

### 1. 건물 고유번호 없이 두 API 매칭하기

**문제:** 국토교통부 매매 API와 전월세 API에 건물 고유번호가 없다. 건물명(`offiNm`)도 `A동`처럼 불완전한 값이 실제로 나온다.

**원인:** 공공 데이터가 수기 입력 기반이라 건물명 표기가 일정하지 않고, 두 API에서 같은 건물을 가리키는 공통 키가 없다.

**해결:** `(sggCd, umdNm, jibun)` 조합을 건물 식별 키로 사용. 지번은 `0590-0004 → 590-4` 형식으로 정규화해 표기 불일치를 제거. 건물명은 통계 Job이 매일 가장 자주 나온 이름으로 갱신.

**결과:** 별도 ID 없이도 두 API의 거래를 같은 건물에 연결. 매칭률 71.4% (매매 거래 건물 1,990개 중 전세도 있는 건물 1,420개, 서울 202512~202611 기준).

---

### 2. 거래 건수가 적을 때의 통계 처리

**문제:** 오피스텔은 거래가 드문 건물이 많다. 1~2건만으로 계산한 전세가율을 그대로 보여주면 오해를 살 수 있다.

**원인:** 최근 12개월 같은 건물·면적 구간 거래가 없거나 매매·전세 한쪽만 있으면 전세가율을 낼 수 없다.

**해결:**
- 전세가율 = 최근 12개월 신규 전세 평균 ÷ 매매 평균 × 100으로 정의. 한쪽이 0건이면 `UNKNOWN` 등급으로 처리.
- 통계에서 제외하는 거래를 명시: 해제된 매매, 월세, 갱신 계약, 계약갱신요구권 사용 계약(시세보다 낮아 평균을 왜곡).
- 화면에 근거 건수(매매 N건, 전세 N건)를 항상 표시하고, 거래 부족 시 사유를 안내.

**결과:** 전세가율 계산 불가 비율 64.8% (4,262개 건물·면적 구간 중 2,763개 UNKNOWN, 서울 202512~202611 기준). UNKNOWN의 대부분은 매매 또는 전세 거래가 한쪽만 있는 케이스. 사용자가 수치의 신뢰도를 직접 판단 가능.

---

### 3. 인덱스·캐시 적용 효과 측정

**문제:** 위험 건물 목록(A-03) 등 집계 쿼리가 데이터가 많아질수록 느려진다.

**원인:** `building_stat` 풀스캔 + filesort, Redis 캐시 미적용.

**해결:**
- `idx_stat_ratio(risk_level, jeonse_ratio)` 커버링 인덱스로 전세가율 필터·정렬을 인덱스만으로 처리.
- `idx_trade_stat`, `idx_rent_stat`으로 월별 집계 쿼리 범위 스캔.
- Redis TTL 24시간 캐시 적용. 통계 Job 완료 시 4개 캐시 전체 삭제.
- Redis 장애 시 `CacheErrorHandler`로 경고 로그 후 DB 직접 조회로 폴백.

**결과 (서울 전체 12개월: 매매 11,427건·전세 92,430건·통계 4,262행):**

| 엔드포인트 | 인덱스X·캐시X | 인덱스O·캐시X | 인덱스O·캐시O |
|-----------|------------|------------|------------|
| A-03 위험 목록 | 13.3ms | 12.5ms | 16.3ms |
| A-05 건물 상세 | 61.9ms | 61.6ms | 69.6ms |
| A-06 월별 추이 | 10.2ms | 10.7ms | 13.1ms |

> 현재 데이터 규모에서는 인덱스와 캐시의 개선 효과가 거의 없었다. 소규모 데이터가 MySQL 버퍼풀에 이미 올라와 있어 인덱스 적용 전후 차이가 미미하고, Redis 캐시는 로컬 Docker 왕복 오버헤드가 버퍼풀 조회보다 커 오히려 느렸다.
>
> 그래도 유지한 이유: 운영 환경에서 데이터가 늘어나면 대용량 집계 쿼리는 버퍼풀 외부까지 스캔하면서 효과가 뚜렷해진다. Redis 캐시의 실제 가치는 단일 요청 속도가 아니라 동시 요청 급증 시 DB 커넥션풀 보호에 있다.

> 자세한 측정 방법과 EXPLAIN 분석 → [docs/performance.md](docs/performance.md)

---

### 4. 데이터 갱신 후에도 이전 캐시가 보이는 문제

**문제:** 통계 Job이 완료된 후에도 위험 건물 목록·건물 상세 등 API 응답이 갱신 전 값으로 보임.

**원인:**
1. `CacheEvictService.evictAll()`이 같은 클래스의 `@CacheEvict` 메서드를 직접 호출. Spring AOP는 외부에서 프록시를 통해 호출될 때만 동작하므로 내부 호출 시 캐시가 삭제되지 않음.
2. Admin API에서 stat Job을 수동 실행할 때 캐시 삭제 로직이 없어, 스케줄러 경로에서만 캐시가 삭제됨.

**해결:**
- `evictAll()`에 `@Caching(evict = {...})`로 4개 캐시 삭제를 직접 선언. 내부 호출 여부와 무관하게 프록시가 처리.
- AdminController에서 stat Job COMPLETED 시 `cacheEvictService.evictAll()` 호출 추가.

**결과:** 스케줄러·Admin API 어느 경로로 stat Job을 실행해도 완료 즉시 캐시가 삭제됨.

---

### 5. x86 로컬에서는 되는데 ARM 서버에서 배포 실패

| 증상 | 원인 | 해결 |
|------|------|------|
| `eclipse-temurin:17-jre-alpine` 이미지 pull 실패 | alpine 태그는 ARM64 멀티 아키텍처를 지원하지 않음 | `eclipse-temurin:17-jre`(Debian 기반, ARM64 지원)로 변경 |
| 첫 배포 시 Spring Batch Job 실행 오류 | `spring.batch.jdbc.initialize-schema: always`가 local 프로파일에만 설정, prod 프로파일에서 배치 메타 테이블 미생성 | docker-compose.yml backend environment에 `SPRING_BATCH_JDBC_INITIALIZE_SCHEMA: always` 추가 |

**결과 (Oracle Cloud Ampere A1 ARM64 서버 실측):**

| 작업 | 건수 | 소요 시간 |
|------|------|---------|
| 전월세 수집 (서울 12개월) | 93,447건 | 약 1분 37초 |
| 매매 수집 (서울 12개월) | 12,363건 | 약 26초 |

(API 호출 시간 포함)

---

## 데이터 정제 규칙 요약

| 규칙 | 적용 이유 |
|------|---------|
| 모든 문자열 trim, 빈 문자열 → null | 공백 한 칸(`" "`)으로 오는 빈 값 처리 |
| 금액 쉼표 제거 후 Long (만원 단위) | `"78,000"` 형식으로 옴 |
| 지번 앞자리 0 제거 (`0590-0004 → 590-4`) | 두 API 간 표기 불일치 |
| `floor` null → 0 저장 | MySQL UNIQUE 키는 null끼리 중복을 허용하기 때문 |
| 해제 거래·월세·갱신·갱신요구권 통계 제외 | 시세를 왜곡하는 계약 유형 |
| 건물명 = 가장 자주 나온 이름 | `A동` 등 부정확한 값이 섞임 |

---

## 한계와 향후 개선

**현재 한계**
- 호실별 가격이 아닌 같은 건물·면적대의 평균. 층·향에 따른 차이 미반영.
- 한 지번에 동이 여러 개인 단지는 한 건물로 묶임.
- 근저당, 선순위 보증금, 임대인 체납 등 실제 위험 요소 미제공.
- 위험 등급 기준은 서비스 자체 기준(60/70/80% 임계값).
- 표본이 적은 건물은 전세가율 100% 초과 이상치가 나올 수 있음.

**향후 개선**
- 수도권 → 전국 확장 (호출량 분산 적재)
- 법인 거래 비율, 직거래 비율 보조 지표 추가
- 월세 → 전세 환산가 반영으로 표본 확대
- 관심 건물 등록 및 전세가율 변화 알림
- 최소 거래 건수 기준·이상치 제외·구별 평균 중앙값 계산

---

## 로컬 실행 방법

### 사전 조건
- Docker Desktop, Java 17, Node.js 22

### 실행

```powershell
# 1. MySQL, Redis 컨테이너 시작
docker compose -f docker-compose.dev.yml up -d

# 2. 환경변수 설정 (PowerShell)
$env:PUBLIC_DATA_KEY = "국토교통부_API_Decoding_키"

# 3. 백엔드 실행 (http://localhost:8080)
./backend/gradlew.bat -p backend bootRun --args='--spring.profiles.active=local'

# 4. 프론트엔드 실행 (http://localhost:5173)
cd frontend && npm install && npm run dev
```

### 초기 데이터 적재 (서버 실행 후)

```powershell
# 최근 12개월 서울 전체 매매·전월세 수집 (각각 실행)
Invoke-RestMethod -Method POST http://localhost:8080/api/admin/collect `
  -Headers @{"X-ADMIN-TOKEN"="local-dev-token"} `
  -ContentType "application/json" `
  -Body '{"job":"trade","fromYm":"202512","toYm":"202611"}'

Invoke-RestMethod -Method POST http://localhost:8080/api/admin/collect `
  -Headers @{"X-ADMIN-TOKEN"="local-dev-token"} `
  -ContentType "application/json" `
  -Body '{"job":"rent","fromYm":"202512","toYm":"202611"}'

# 수집 완료 후 통계 Job 실행 (전세가율·위험 등급 계산)
Invoke-RestMethod -Method POST http://localhost:8080/api/admin/collect `
  -Headers @{"X-ADMIN-TOKEN"="local-dev-token"} `
  -ContentType "application/json" `
  -Body '{"job":"stat"}'
```

---

## 배포 (Oracle Cloud Ampere A1)

서버: Oracle Cloud Ampere A1(ARM64, Ubuntu 22.04), 고정 IP `129.154.62.142`

### 1. OCI Security List에서 80 포트 허용

OCI 콘솔 → VCN → Security List → Ingress Rule 추가:
- Protocol: TCP, Source: 0.0.0.0/0, Destination Port: 80

### 2. 서버에서 iptables 허용

```bash
sudo iptables -I INPUT -p tcp --dport 80 -j ACCEPT
```

### 3. 배포

```bash
# 프로젝트 클론
git clone https://github.com/<GITHUB_USERNAME>/jeonse-check.git
cd jeonse-check

# .env 작성 (.env.example 참고, 실제 값으로 채울 것)
cp .env.example .env
vi .env

# 빌드 & 실행 (서버에서 직접 빌드)
docker compose up -d --build

# 로그 확인
docker compose logs -f backend
```

### 4. 초기 데이터 적재

```bash
# 서버에서 실행
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"trade","fromYm":"202512","toYm":"202611"}'

curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"rent","fromYm":"202512","toYm":"202611"}'

# 수집 완료 후 통계 Job
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"stat"}'
```

자세한 절차 → [docs/deploy.md](docs/deploy.md), Jenkins CI/CD → [docs/jenkins.md](docs/jenkins.md)
