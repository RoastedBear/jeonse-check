# 오피스텔 전세가율 서비스 설계서

작성일: 2026-12-02

서울 오피스텔 매매·전세 실거래를 매일 수집해, 계약하려는 건물의 \*\*전세가율(전세가 ÷ 매매가)\*\*과 위험 등급을 보여주는 웹 서비스다. 사회초년생이 계약 전에 깡통전세 위험을 스스로 확인하게 하는 것이 목표다.

## 1. 개요

### 1.1 목표

- 건물 하나를 검색하면 면적 구간별 전세가율, 위험 등급, 근거 거래 건수를 3초 안에 보여준다.
- 구 단위로 평균 전세가율과 위험 건물 수를 비교해 지역 감을 잡게 한다.
- 포트폴리오로서 공공 API 수집·정제, 식별키 없는 데이터 매칭, 배치, 캐싱, CI/CD를 한 프로젝트에서 보여준다.

### 1.2 대상 사용자

| 사용자 | 상황 | 서비스에서 얻는 것 |
| --- | --- | --- |
| 사회초년생 세입자 | 오피스텔 전세 계약을 앞두고 있음 | 이 건물·이 면적대의 전세가율과 위험 등급 |
| 이사를 고민하는 직장인 | 어느 구가 상대적으로 안전한지 모름 | 구별 평균 전세가율, 위험 건물 목록 |
| 면접관 (포트폴리오 독자) | 3분 안에 프로젝트를 파악 | 문제 정의, 데이터 처리, 성능 수치 |

### 1.3 왜 오피스텔인가

- 전세사기 피해 주택 중 오피스텔이 다세대 다음으로 많다(약 21%). 피해자의 약 75%가 20\~30대다.
- 피해가 많은 유형 중 매매와 전세가 같은 단위(호실)로 거래돼 전세가율을 계산할 수 있는 유형이 오피스텔이다. 다세대는 매매가 드물고, 다가구는 건물 통째로 매매된다.
- 가장 흔한 수법인 무자본 갭투기는 전세가가 매매가에 가까운 집에서 일어난다. 전세가율이 그 신호가 된다.

### 1.4 범위

| 포함 | 제외 (이유) |
| --- | --- |
| 서울 25개 구 오피스텔 매매·전월세, 최근 12개월 + 매일 갱신 | 수도권·전국 (호출량, 일정) |
| 건물·면적 구간별 전세가율, 위험 등급 | 호실별 가격 (동·호 정보 비공개) |
| 건물 검색, 건물 상세, 구별 요약, 위험 건물 목록 | 다가구·다세대 (선순위 보증금 정보 없음) |
| 월별 매매·전세 추이 차트, 거래 내역 | 회원, 관심 건물 알림, 지도 |
| Redis 캐싱, Docker Compose, Jenkins 배포 | 다중 서버, 무중단 배포 |

**이 서비스가 판단하지 않는 것:** 등기부등본상 근저당, 선순위 채권, 임대인 체납 여부. 화면에 반드시 확인하라고 안내한다.

## 2. 용어 정의

| 용어 | 정의 |
| --- | --- |
| 전세가율 | 같은 건물·같은 면적 구간의 신규 전세 평균 보증금 ÷ 매매 평균가 × 100 (%) |
| 깡통전세 | 보증금이 매매가에 가깝거나 넘어서, 집을 팔아도 보증금을 돌려받기 어려운 전세 |
| 건물 | 같은 (구 코드, 법정동, 지번)을 가진 오피스텔. 이 서비스의 기본 단위 |
| 면적 구간 | 전용면적을 나눈 구간. 20㎡ 미만 / 20\~30 / 30\~40 / 40\~60 / 60 이상 |
| 법정동 코드 (LAWD\_CD) | 행정표준코드의 앞 5자리 = 시군구 코드. 예: 마포구 11440 |
| 계약년월 (DEAL\_YMD) | 계약 체결 연월 6자리. 예: 202510 |
| 해제 거래 | 신고 후 계약이 취소된 매매. `cdealType`에 값이 들어온다 |
| 신규 / 갱신 | 전월세 계약 구분. 갱신은 인상 상한(5%) 때문에 시세보다 낮을 수 있다 |
| 계약갱신요구권 | 세입자가 2년 연장을 요구하는 권리. 사용한 계약도 시세 계산에서 뺀다 |
| 전세 | 전월세 중 월세(`monthlyRent`)가 0인 계약 |
| 근거 건수 | 전세가율 계산에 쓰인 매매 건수와 전세 건수 |

## 3. 기능 요구사항

### 3.1 사용자 시나리오

1. 사용자가 메인에서 "상암동 이안"처럼 건물명이나 동 이름을 입력한다.
2. 검색 결과에서 건물을 고르면 건물 상세 화면으로 이동한다.
3. 자신이 보는 매물의 면적 구간(예: 20\~30㎡) 탭을 고른다.
4. "전세가율 87% · 위험 (매매 4건, 전세 11건 기준)"을 보고, 월별 매매·전세 추이와 실제 거래 내역을 확인한다.
5. 위험이 높으면 같은 구의 다른 건물이나 구별 요약을 보고 대안을 찾는다.

### 3.2 기능 목록

| ID | 기능 | 설명 | 우선순위 |
| --- | --- | --- | --- |
| F-01 | 매매 수집 | 서울 25개 구 오피스텔 매매 실거래를 매일 수집 | 필수 |
| F-02 | 전월세 수집 | 서울 25개 구 오피스텔 전월세 실거래를 매일 수집 | 필수 |
| F-03 | 건물 매칭 | 두 데이터를 (구 코드, 법정동, 지번)으로 같은 건물에 연결 | 필수 |
| F-04 | 전세가율 계산 | 건물·면적 구간별 전세가율과 위험 등급을 매일 계산 | 필수 |
| F-05 | 건물 검색 | 건물명, 법정동, 지번으로 검색 (최대 20건) | 필수 |
| F-06 | 건물 상세 | 면적 구간별 전세가율, 근거 건수, 안내 문구 | 필수 |
| F-07 | 월별 추이 | 건물·면적 구간의 월별 매매·전세 평균 차트 | 필수 |
| F-08 | 거래 내역 | 건물의 매매, 전월세 내역 (필터, 페이지) | 필수 |
| F-09 | 구별 요약 | 구별 평균 전세가율, 위험 건물 수 | 필수 |
| F-10 | 위험 건물 목록 | 전세가율 높은 순 목록, 구 필터 | 필수 |
| F-11 | 구 내 건물 목록 | 위험 등급 필터, 전세가율 정렬 | 선택 |
| F-12 | 수동 수집 | 관리자 토큰으로 수집 Job 실행 | 필수 |

## 4. 비기능 요구사항

| 항목 | 목표 | 확인 방법 |
| --- | --- | --- |
| 응답 속도 | 조회 API p95 200ms 이하 (캐시 적중 시 50ms 이하) | 측정 스크립트 100회, docs/performance.md |
| 데이터 최신성 | 매일 03:00\~04:00 사이 전날까지 신고분 반영 | 배치 실행 이력 |
| 배치 시간 | 매일 정기 수집 + 통계 30분 이내 | Spring Batch 메타 테이블 |
| 외부 API 의존 | API 장애 시에도 조회 서비스는 마지막 데이터로 정상 응답 | API 차단 상태에서 조회 테스트 |
| 캐시 의존 | Redis 장애 시에도 DB로 응답 | Redis 중지 상태에서 조회 테스트 |
| 보안 | 인증키·DB 비밀번호는 코드와 Git에 없음 | 저장소 검색 |
| 관리 기능 보호 | 관리 API는 토큰 없으면 401 | 컨트롤러 테스트 |
| 신뢰성 표시 | 모든 전세가율 옆에 근거 건수와 추정치 안내 | 화면 확인 |

```mermaid
flowchart LR
  Browser[브라우저 / React] --> Nginx[Nginx<br/>정적 파일 · /api 프록시]
  subgraph EC2[EC2 · Docker Compose]
    Nginx --> API[Spring Boot API]
    API -->|캐시| Redis[(Redis)]
    API -->|조회| MySQL[(MySQL)]
    Batch[Spring Batch<br/>수집 · 집계 Job] -->|upsert| MySQL
  end
  PublicAPI[공공데이터 API<br/>매매 · 전월세 XML] -->|매일 03:00| Batch
  GitHub -->|Webhook| Jenkins -->|docker compose up| EC2
```

### 5.1 구성 요소

| 구성 요소 | 역할 |
| --- | --- |
| Nginx | React 빌드 결과 제공, `/api` 요청을 backend로 프록시 |
| Spring Boot (API) | 조회 REST API, 관리용 수집 실행 API |
| Spring Batch (같은 앱) | 매매·전월세 수집 Job, 통계 Job, 스케줄러 |
| MySQL 8 | 원본 거래, 건물, 통계, Batch 메타 테이블 |
| Redis | 조회 결과 캐시 |
| Jenkins | 빌드, 테스트, 이미지 푸시, EC2 배포 |

API와 배치는 하나의 Spring Boot 앱에 둔다. 두 개로 나누면 배포가 복잡해지고, 하루 한 번 도는 배치가 API 성능에 주는 영향이 작기 때문이다.

### 5.2 기술 스택

| 구분 | 선택 | 이유 |
| --- | --- | --- |
| 언어·빌드 | Java 17, Gradle (Groovy DSL) | 개발 환경(Windows)과 팀 관례 |
| 프레임워크 | Spring Boot 3.x |  |
| 데이터 접근 | Spring Data JPA, QueryDSL, JdbcTemplate | 조회는 JPA·QueryDSL, 대량 upsert는 JdbcTemplate |
| 배치 | Spring Batch | 재시도, 실행 이력, 재실행 관리 |
| 외부 호출 | RestClient + Jackson XML | XML 응답 파싱 |
| 캐시 | Spring Cache + Redis |  |
| 문서 | springdoc-openapi (Swagger UI) | 프론트 연동 확인 |
| 프론트 | React, TypeScript, Vite, TanStack Query, React Router, Recharts, Tailwind CSS |  |
| 인프라 | Docker Compose, Nginx, AWS EC2 (t3.small), Jenkins, Docker Hub |  |

### 5.3 레포·패키지 구조

```text
jeonse-check/
├─ CLAUDE.md
├─ docs/                    # design.md, performance.md, deploy.md, jenkins.md
├─ backend/
│  └─ src/main/java/com/jeonsecheck/
│     ├─ client/            # 공공 API 클라이언트, 매매·전월세 XML DTO
│     ├─ batch/             # 수집 Job 2개, 통계 Job, 스케줄러
│     ├─ domain/            # 엔티티, Repository, 면적 구간·위험 등급 로직
│     ├─ api/               # Controller, Service, 응답 DTO
│     └─ global/            # 설정, 예외 처리, 캐시, 공통 유틸
├─ frontend/
│  └─ src/ (api, components, pages, utils)
├─ docker-compose.dev.yml     # 로컬: MySQL, Redis
├─ docker-compose.yml         # 배포: nginx, backend, mysql, redis
└─ Jenkinsfile
```

## 5. 시스템 아키텍처

수집(쓰기)과 조회(읽기)를 분리한다. 배치가 하루 한 번 MySQL을 갱신하고, 사용자 요청은 Nginx → Spring Boot API → Redis(없으면 MySQL) 순서로 처리된다. 모두 EC2 한 대의 Docker Compose 위에서 돌고, 배포는 Jenkins가 맡는다.

## 6. 외부 API 명세

국토교통부 [오피스텔 매매 실거래가 자료](https://www.data.go.kr/data/15126464/openapi.do)와 [오피스텔 전월세 실거래가 상세 자료](https://www.data.go.kr/data/15126475/openapi.do)를 쓴다. 두 API는 REST·XML이고 요청 변수가 같다. 아래 필드와 값은 2026-12-01 마포구(11440) 2025년 10월 실제 응답으로 확인했다.

### 6.1 요청

| API | 요청 주소 |
| --- | --- |
| 매매 | `GET https://apis.data.go.kr/1613000/RTMSDataSvcOffiTrade/getRTMSDataSvcOffiTrade` |
| 전월세 | `GET https://apis.data.go.kr/1613000/RTMSDataSvcOffiRent/getRTMSDataSvcOffiRent` |

| 변수 | 필수 | 예시 | 설명 |
| --- | --- | --- | --- |
| `serviceKey` | O | 환경변수 | Decoding 키. URI 빌더가 한 번만 인코딩하게 한다 |
| `LAWD_CD` | O | `11440` | 법정동 코드 앞 5자리 |
| `DEAL_YMD` | O | `202510` | 계약년월 |
| `pageNo` | O | `1` | 페이지 번호 |
| `numOfRows` | O | `1000` | 페이지당 건수 |

### 6.2 응답 필드

공통 필드

| 필드 | 의미 | 실제 값 | 매핑 |
| --- | --- | --- | --- |
| `sggCd` | 구 코드 | `11440` | building.lawd\_cd |
| `sggNm` | 구 이름 | `마포구` | 사용 안 함 (region에 있음) |
| `umdNm` | 법정동 | `상암동` | building.umd\_name |
| `jibun` | 지번 | `1654`, `590-4` | building.jibun |
| `offiNm` | 건물명 | `DMC 이안상암1단지`, `A동` | building.name 후보 |
| `buildYear` | 건축년도 | `2007`, 공백 | building.build\_year |
| `excluUseAr` | 전용면적 ㎡ | `99.97`, `16.5` | exclusive\_area |
| `floor` | 층 | `17` | floor |
| `dealYear`, `dealMonth`, `dealDay` | 계약일 | `2025`, `10`, `29` | deal\_date |

매매 전용

| 필드 | 의미 | 실제 값 | 매핑 |
| --- | --- | --- | --- |
| `dealAmount` | 거래금액 (만원) | `78,000` | deal\_amount |
| `cdealType`, `cdealDay` | 해제 여부, 해제일 | 공백 | cancelled, cancel\_date |
| `dealingGbn` | 거래 유형 | `중개거래`, `직거래` | dealing\_type |
| `buyerGbn`, `slerGbn` | 매수·매도자 구분 | `개인`, `법인` | 사용 안 함 (향후 법인 거래 표시) |
| `estateAgentSggNm` | 중개사 소재지 | `서울 마포구` | 사용 안 함 |

전월세 전용

| 필드 | 의미 | 실제 값 | 매핑 |
| --- | --- | --- | --- |
| `deposit` | 보증금 (만원) | `12,800` | deposit |
| `monthlyRent` | 월세 (만원) | `0`, `77` | monthly\_rent |
| `contractType` | 신규 / 갱신 | `신규`, `갱신`, 공백 | contract\_type |
| `contractTerm` | 계약기간 | `25.11~27.11` | contract\_term |
| `preDeposit`, `preMonthlyRent` | 종전 보증금·월세 | `1,000`, `73` | pre\_deposit, pre\_monthly\_rent |
| `useRRRight` | 계약갱신요구권 사용 | 공백 | use\_rr\_right |

### 6.3 오류 응답

정상이면 `header.resultCode = 000`이다. 인증 오류는 다른 XML 구조(`OpenAPI_ServiceResponse` > `cmmMsgHeader`)로 온다.

| 오류 | 의미 | 처리 |
| --- | --- | --- |
| `SERVICE_KEY_IS_NOT_REGISTERED_ERROR` | 키 미등록·이중 인코딩 | 재시도하지 않고 Job 즉시 실패 |
| `LIMITED_NUMBER_OF_SERVICE_REQUESTS_EXCEEDS_ERROR` | 일일 트래픽 초과 | 재시도하지 않고 Job 중단, 다음 날 재실행 |
| 타임아웃, 5xx | 일시 장애 | 최대 3회 재시도 (1초, 2초, 4초) |

### 6.4 호출량

| 구분 | 계산 | 호출 수 |
| --- | --- | --- |
| 마포구 한 달 건수 | 매매 77건, 전월세 397건 | 각 1회 (`numOfRows=1000`) |
| 초기 적재 | 2개 API × 25개 구 × 12개월 | 약 600회 |
| 매일 정기 수집 | 2개 API × 25개 구 × 최근 3개월 | 약 150회 |

개발계정 일일 한도는 마이페이지에서 확인한다. 한도 안에서 초기 적재를 하루에 끝낼 수 있다.

## 7. 데이터 정제·매칭 규칙

응답을 받은 뒤 아래 순서로 처리한다. 규칙은 모두 실제 응답에서 확인한 것이다.

1. **공백 정리**: 모든 문자열을 trim하고, 빈 문자열이면 null로 바꾼다. 빈 값이 공백 한 칸(`" "`)으로 오기 때문이다.
2. **숫자 변환**: 금액(`dealAmount`, `deposit`, `preDeposit`)은 쉼표를 지우고 Long으로, 면적은 BigDecimal로, 층·연도는 Integer로 바꾼다. 변환에 실패하면 그 행을 건너뛰고 경고 로그를 남긴다.
3. **날짜 조합**: `dealYear`, `dealMonth`, `dealDay`를 LocalDate로 합친다.
4. **지번 정규화**: 공백을 지우고, `0590-0004`처럼 앞에 0이 붙은 형식이 오면 `590-4`로 맞춘다.
5. **건물 매칭**: (구 코드, 법정동, 지번)으로 `building`을 찾고, 없으면 만든다.
6. **구분 값 변환**: 해제 여부, 전세 여부, 갱신 여부를 boolean·enum으로 바꾼다.
7. **저장**: 중복 키가 같으면 갱신하고, 없으면 새로 넣는다(upsert).

### 7.1 건물 매칭 규칙

| 규칙 | 이유 |
| --- | --- |
| 키 = `(sggCd, umdNm, jibun)` | 두 API 모두 건물 고유번호가 없다. 이 세 값은 두 API에 다 있다 |
| 법정동까지 키에 포함 | 같은 구 안에서도 동이 다르면 같은 지번이 있을 수 있다 |
| 건물명(`offiNm`)은 키에 넣지 않음 | `A동`처럼 부정확한 값이 실제로 있다. 표기가 API마다 다를 수 있다 |
| 대표 건물명 = 가장 자주 나온 이름 | 통계 Job이 매일 다시 정한다 |
| 한 지번에 여러 동이 있으면 한 건물로 묶음 | MVP의 한계. 건물명 종류 수로 규모를 측정해 README에 적는다 |

### 7.2 통계 포함·제외 기준

| 데이터 | 저장 | 전세가율 통계 |
| --- | --- | --- |
| 정상 매매 | O | 포함 |
| 해제된 매매 (`cdealType` 값 있음) | O, `cancelled = true` | 제외 |
| 신규 전세 (`monthlyRent = 0`, `contractType = 신규`) | O | 포함 |
| 구분 공백 전세 (`contractType` 공백) | O | 포함 (신규로 간주) |
| 갱신 전세 (`contractType = 갱신`) | O | 제외: 인상 상한 때문에 시세보다 낮다 |
| 계약갱신요구권 사용 | O | 제외 |
| 월세 (`monthlyRent > 0`) | O | 제외: MVP에서는 전세만 다룬다 |

## 8. 전세가율 계산과 위험 등급

건물·면적 구간마다 하루 한 번 계산한다. 기준 기간은 계산일로부터 최근 12개월이다. 오피스텔은 거래가 적어서(마포구 매매 월 77건) 3개월로는 계산되는 건물이 너무 적다.

```latex
\text{전세가율} = \frac{\text{최근 12개월 신규 전세 평균 보증금}}{\text{최근 12개월 매매 평균가}} \times 100
```

### 8.1 면적 구간

| area\_group | 범위 (전용 ㎡) | 주로 해당하는 유형 |
| --- | --- | --- |
| 20 | 20 미만 | 원룸형 |
| 30 | 20 이상 30 미만 | 원룸·1.5룸 |
| 40 | 30 이상 40 미만 | 투룸형 |
| 60 | 40 이상 60 미만 | 투룸·쓰리룸 |
| 999 | 60 이상 | 주거형 대형 |

### 8.2 위험 등급

| 등급 | 전세가율 | 화면 표시 |
| --- | --- | --- |
| SAFE | 60% 미만 | 안전 (초록) |
| NORMAL | 60% 이상 70% 미만 | 보통 (회색) |
| CAUTION | 70% 이상 80% 미만 | 주의 (주황) |
| DANGER | 80% 이상 | 위험 (빨강) |
| UNKNOWN | 매매 또는 전세가 0건 | 거래 부족 (색 없음) |

등급 기준은 서비스 자체 기준이다. 공식 기준이 아니라는 점을 화면에 적는다.

### 8.3 계산 예시

건물 A, 20\~30㎡, 최근 12개월에 매매 4건(평균 15,000만 원), 신규 전세 11건(평균 13,000만 원)이 있다.

- 전세가율 = 13,000 ÷ 15,000 × 100 = 86.67% → DANGER
- 화면: "20\~30㎡ · 전세가율 87% · 위험 (매매 4건, 전세 11건 기준)"

### 8.4 예외 처리

- 매매 0건 또는 전세 0건이면 `jeonse_ratio = null`, `risk_level = UNKNOWN`으로 둔다.
- 근거가 1건뿐이어도 계산은 하지만, 건수를 같이 보여줘서 사용자가 신뢰도를 판단하게 한다.
- 전세가율이 100%를 넘을 수 있다. 값을 자르지 않고 그대로 보여준다. 깡통전세의 가장 강한 신호이기 때문이다.
- 소수점 둘째 자리까지 저장하고, 화면에서는 반올림해 정수로 보여준다.

## 9. DB 설계

테이블은 5개다. `region` 1 : N `building` 1 : N (`offi_trade`, `offi_rent`, `building_stat`) 구조이고, 문자셋은 utf8mb4다. Spring Batch 메타 테이블은 별도로 자동 생성한다.

| 테이블 | 역할 | 예상 행 수 (서울 12개월) |
| --- | --- | --- |
| `region` | 서울 25개 구 | 25 |
| `building` | 오피스텔 건물 (매칭 단위) | 수천 |
| `offi_trade` | 매매 원본 | 수만 |
| `offi_rent` | 전월세 원본 | 수십만 |
| `building_stat` | 건물·면적 구간별 전세가율 | 수천\~만 |

행 수는 마포구 한 달 건수(매매 77, 전월세 397)를 바탕으로 한 어림이다. 초기 적재 후 실제 값으로 바꾼다.

### 9.1 DDL

```sql
CREATE TABLE region (
  lawd_cd   CHAR(5)     NOT NULL PRIMARY KEY,   -- 예: 11440
  sido      VARCHAR(20) NOT NULL,               -- 서울특별시
  sgg_name  VARCHAR(20) NOT NULL                -- 마포구
);

CREATE TABLE building (
  id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  lawd_cd     CHAR(5)      NOT NULL,
  umd_name    VARCHAR(20)  NOT NULL,            -- 법정동
  jibun       VARCHAR(20)  NOT NULL,            -- 정규화된 지번
  name        VARCHAR(100) NULL,                -- 대표 건물명
  build_year  SMALLINT     NULL,
  created_at  DATETIME     NOT NULL,
  updated_at  DATETIME     NOT NULL,
  CONSTRAINT uk_building UNIQUE (lawd_cd, umd_name, jibun),
  CONSTRAINT fk_building_region FOREIGN KEY (lawd_cd) REFERENCES region (lawd_cd),
  INDEX idx_building_name (name)
);

CREATE TABLE offi_trade (
  id              BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  building_id     BIGINT        NOT NULL,
  deal_date       DATE          NOT NULL,
  deal_amount     BIGINT        NOT NULL,       -- 만원
  exclusive_area  DECIMAL(6,2)  NOT NULL,
  area_group      SMALLINT      NOT NULL,       -- 20/30/40/60/999
  floor           SMALLINT      NULL,
  dealing_type    VARCHAR(10)   NULL,           -- 중개거래/직거래
  cancelled       BOOLEAN       NOT NULL DEFAULT FALSE,
  cancel_date     DATE          NULL,
  created_at      DATETIME      NOT NULL,
  updated_at      DATETIME      NOT NULL,
  CONSTRAINT uk_trade UNIQUE (building_id, deal_date, exclusive_area, floor, deal_amount),
  CONSTRAINT fk_trade_building FOREIGN KEY (building_id) REFERENCES building (id),
  INDEX idx_trade_stat (building_id, area_group, deal_date)
);

CREATE TABLE offi_rent (
  id                BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
  building_id       BIGINT        NOT NULL,
  deal_date         DATE          NOT NULL,
  deposit           BIGINT        NOT NULL,     -- 만원
  monthly_rent      BIGINT        NOT NULL,     -- 만원, 0이면 전세
  exclusive_area    DECIMAL(6,2)  NOT NULL,
  area_group        SMALLINT      NOT NULL,
  floor             SMALLINT      NULL,
  contract_type     VARCHAR(10)   NULL,         -- NEW / RENEWAL / null
  contract_term     VARCHAR(20)   NULL,
  pre_deposit       BIGINT        NULL,
  pre_monthly_rent  BIGINT        NULL,
  use_rr_right      BOOLEAN       NOT NULL DEFAULT FALSE,
  created_at        DATETIME      NOT NULL,
  updated_at        DATETIME      NOT NULL,
  CONSTRAINT uk_rent UNIQUE (building_id, deal_date, exclusive_area, floor, deposit, monthly_rent),
  CONSTRAINT fk_rent_building FOREIGN KEY (building_id) REFERENCES building (id),
  INDEX idx_rent_stat (building_id, area_group, deal_date)
);

CREATE TABLE building_stat (
  building_id    BIGINT        NOT NULL,
  area_group     SMALLINT      NOT NULL,
  sale_count     INT           NOT NULL,
  sale_avg       BIGINT        NULL,          -- 만원
  jeonse_count   INT           NOT NULL,
  jeonse_avg     BIGINT        NULL,          -- 만원
  jeonse_ratio   DECIMAL(5,2)  NULL,
  risk_level     VARCHAR(10)   NOT NULL,      -- SAFE/NORMAL/CAUTION/DANGER/UNKNOWN
  calculated_at  DATE          NOT NULL,
  PRIMARY KEY (building_id, area_group),
  CONSTRAINT fk_stat_building FOREIGN KEY (building_id) REFERENCES building (id),
  INDEX idx_stat_ratio (risk_level, jeonse_ratio)
);
```

### 9.2 설계 결정

- **area\_group을 원본에도 저장**한다. 집계와 차트 쿼리가 매번 면적을 구간으로 바꾸지 않고 인덱스를 타게 하기 위해서다.
- **중복 키에 floor가 들어간다.** floor가 null이면 MySQL UNIQUE가 중복을 막지 못하므로, 저장 전에 null을 0으로 바꾼다.
- 평면 구조로 동일 호실의 같은 날 같은 가격 거래가 실제로 두 건이면 하나로 합쳐진다. 드문 경우로 보고 감수한다.
- `building_stat`은 매일 전체를 다시 계산한다. 행 수가 적어서 증분 계산보다 단순하고 안전하다.
- 월별 차트용 집계 테이블은 두지 않는다. 건물 하나의 12개월 거래는 수십 건이라 `idx_*_stat` 인덱스로 바로 집계해도 충분히 빠르다.

## 10. 배치 설계

Job은 3개다. 수집 Job 2개가 원본을 upsert하고, 둘 다 성공하면 통계 Job이 `building_stat`을 다시 만든 뒤 캐시를 비운다.

| Job | 실행 | 파라미터 | 처리 단위 |
| --- | --- | --- | --- |
| `offiTradeCollectJob` | 매일 03:00, 수동 | `fromYm`, `toYm`, `lawdCd`(선택), `runAt` | (구, 연월) 한 조합 |
| `offiRentCollectJob` | 매일 03:30, 수동 | 위와 같음 | (구, 연월) 한 조합 |
| `buildingStatJob` | 두 수집 Job 뒤, 수동 | `baseDate`, `runAt` | 전체 한 번 |

### 10.1 수집 Job 동작

1. Partitioner가 (구 코드, 연월) 목록을 만든다. 예: 초기 적재는 25 × 12 = 300개.
2. 각 조합마다 Reader가 API를 페이지 단위로 호출하고, `totalCount`를 보고 다음 페이지를 읽는다.
3. Processor가 7장의 정제 규칙을 적용한다.
4. Writer가 청크(1,000건) 단위로 건물을 찾거나 만들고, 거래를 `INSERT ... ON DUPLICATE KEY UPDATE`로 저장한다.
5. 조합 하나가 끝날 때마다 읽은 건수, 저장 건수, 건너뛴 건수를 StepExecution에 남긴다.

### 10.2 멱등성과 재실행

- 같은 기간을 몇 번 다시 돌려도 결과가 같다. 중복 키 upsert라 행이 늘지 않는다.
- 해제가 늦게 반영돼도 같은 키로 들어와 `cancelled`, `cancel_date`만 바뀐다.
- `runAt` 파라미터로 같은 날 재실행을 허용한다.
- 매일 최근 3개월을 다시 받는다. 신고 기한이 계약 후 30일이라 지난달 거래가 늦게 들어오기 때문이다.

### 10.3 실패 처리

| 상황 | 처리 |
| --- | --- |
| 타임아웃, 5xx | 최대 3회 재시도 (1·2·4초), 그래도 실패하면 해당 (구, 연월)만 건너뛰고 기록 |
| 인증키 오류 | 재시도 없이 Job 실패 |
| 트래픽 초과 | 재시도 없이 Job 중단, 남은 조합은 다음 날 재실행 |
| 행 단위 변환 실패 | 해당 행만 skip (Job당 최대 100행), 경고 로그 |
| 수집 Job 실패 | 통계 Job을 실행하지 않고 어제 통계를 유지 |

### 10.4 통계 Job 동작

1. 트랜잭션을 열고 `building_stat`을 전부 지운다.
2. `offi_trade`, `offi_rent`를 (building\_id, area\_group)으로 GROUP BY 해 최근 12개월 건수와 평균을 구한다. 7.2의 제외 기준을 WHERE에 넣는다.
3. 전세가율과 등급을 계산해 저장한다. 등급 판정은 자바 클래스(`RiskLevel.of(ratio)`)에 둔다.
4. `building.name`을 가장 자주 나온 건물명으로 갱신한다.
5. 커밋 후 통계 관련 캐시를 비우고, 등급별 건물 수와 UNKNOWN 비율을 로그로 남긴다.

## 11. REST API 명세

기본 경로는 `/api`, 응답은 JSON, 금액 단위는 만원, 날짜는 `yyyy-MM-dd`다. 목록은 `page`(0부터), `size`(기본 20, 최대 100)를 받는다.

| ID | Method | 경로 | 설명 | 주요 파라미터 | 캐시 | 기능 |
| --- | --- | --- | --- | --- | --- | --- |
| A-01 | GET | `/api/regions` | 구 목록 + 평균 전세가율, 위험 건물 수 | 없음 | O | F-09 |
| A-02 | GET | `/api/buildings/search` | 건물 검색 (최대 20건) | `keyword`(2자 이상), `lawdCd` |  | F-05 |
| A-03 | GET | `/api/buildings/risky` | 위험·주의 건물, 전세가율 높은 순 | `lawdCd`, `minRatio`(기본 70), `page`, `size` | O | F-10 |
| A-04 | GET | `/api/regions/{lawdCd}/buildings` | 구 내 건물 목록 | `riskLevel`, `sort`(ratio/name), `page`, `size` |  | F-11 |
| A-05 | GET | `/api/buildings/{id}` | 건물 정보 + 면적 구간별 통계 | 없음 | O | F-06 |
| A-06 | GET | `/api/buildings/{id}/monthly` | 월별 매매·전세 평균 | `areaGroup`(필수) | O | F-07 |
| A-07 | GET | `/api/buildings/{id}/trades` | 매매 내역, 최신순 | `areaGroup`, `includeCancelled`, `page`, `size` |  | F-08 |
| A-08 | GET | `/api/buildings/{id}/rents` | 전월세 내역, 최신순 | `areaGroup`, `type`(JEONSE/MONTHLY), `page`, `size` |  | F-08 |
| A-09 | POST | `/api/admin/collect` | 수집 Job 실행 | body: `job`, `fromYm`, `toYm`, `lawdCd` / 헤더 `X-ADMIN-TOKEN` |  | F-12 |

### 11.1 응답 예시: A-05 건물 상세

```json
{
  "id": 1203,
  "name": "DMC 이안상암1단지",
  "address": "서울 마포구 상암동 1654",
  "buildYear": 2007,
  "stats": [
    {
      "areaGroup": 30,
      "areaLabel": "20~30㎡",
      "saleCount": 4,
      "saleAvg": 15000,
      "jeonseCount": 11,
      "jeonseAvg": 13000,
      "jeonseRatio": 86.67,
      "riskLevel": "DANGER"
    }
  ],
  "calculatedAt": "2026-12-02"
}
```

예시 값은 형식을 보여주기 위한 것이고 실제 데이터가 아니다.

### 11.2 응답 예시: A-06 월별 추이

```json
{
  "buildingId": 1203,
  "areaGroup": 30,
  "months": [
    { "ym": "2025-11", "saleAvg": 14800, "saleCount": 1, "jeonseAvg": 12900, "jeonseCount": 2 },
    { "ym": "2025-12", "saleAvg": null, "saleCount": 0, "jeonseAvg": 13100, "jeonseCount": 1 }
  ]
}
```

거래가 없는 달도 12개월을 모두 내려주고 평균은 null로 둔다. 차트가 끊긴 선으로 그려지게 하기 위해서다.

### 11.3 공통 형식

```json
// 목록
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 135 }

// 에러
{ "code": "BUILDING_NOT_FOUND", "message": "건물을 찾을 수 없습니다." }
```

## 12. 캐싱 전략

데이터가 하루 한 번만 바뀌므로, 조회 결과를 Redis에 하루 동안 두고 통계 Job이 끝나면 한 번에 비운다.

| 캐시 이름 | 키 | 대상 API | TTL |
| --- | --- | --- | --- |
| `regions` | `all` | A-01 | 24시간 |
| `riskyBuildings` | `{lawdCd}:{minRatio}:{page}:{size}` | A-03 | 24시간 |
| `buildingDetail` | `{id}` | A-05 | 24시간 |
| `buildingMonthly` | `{id}:{areaGroup}` | A-06 | 24시간 |

- 직렬화는 JSON(`GenericJackson2JsonRedisSerializer`)으로 해서 redis-cli로 내용을 확인할 수 있게 한다.
- 무효화: `buildingStatJob` 성공 후 위 4개 캐시를 모두 비운다(`@CacheEvict(allEntries = true)`).
- 검색(A-02)과 거래 내역(A-07, A-08)은 조합이 너무 많아 캐시하지 않는다.
- Redis 장애 시 `CacheErrorHandler`가 오류를 로그만 남기고 DB로 응답한다.
- 효과는 캐시·인덱스 적용 전후 응답시간(평균, p95)으로 측정해 docs/performance.md에 남긴다.

## 13. 프론트엔드 화면 설계

화면은 3개다. 모든 화면에서 로딩, 에러, 빈 결과를 따로 표시한다.

| 경로 | 화면 | 구성 | API |
| --- | --- | --- | --- |
| `/` | 메인 | 건물 검색창, 구별 전세가율 카드 25개, 위험 건물 TOP 10 | A-01, A-02, A-03 |
| `/regions/:lawdCd` | 지역 | 구 요약, 건물 목록(등급 필터, 정렬, 페이지) | A-01, A-04 |
| `/buildings/:id` | 건물 상세 | 건물 정보, 면적 탭, 전세가율 배지, 안내 문구, 월별 차트, 매매·전월세 내역 | A-05\~A-08 |

### 13.1 건물 상세 화면

1. **상단**: 건물명, 주소(서울 마포구 상암동 1654), 건축년도.
2. **면적 탭**: 통계가 있는 구간만 보여준다. 기본 선택은 근거 건수가 가장 많은 구간.
3. **핵심 한 줄**: "20\~30㎡ · 전세가율 87% · 위험 (매매 4건, 전세 11건 기준)"과 등급 색 배지. UNKNOWN이면 "거래 부족"과 어느 쪽 거래가 없는지 표시.
4. **안내 문구**: "같은 건물·같은 면적대의 최근 12개월 평균으로 낸 추정치이며 호실별 가격이 아닙니다. 등급은 서비스 자체 기준입니다. 계약 전 등기부등본과 선순위 채권을 꼭 확인하세요."
5. **월별 차트**: x축 12개월, 매매 평균과 전세 평균 두 선. 거래 없는 달은 선을 끊는다.
6. **거래 내역**: 매매 표(해제 거래는 취소선)와 전월세 표(전세/월세 필터, 갱신 표시).

### 13.2 프론트 구조

| 폴더 | 내용 |
| --- | --- |
| `src/api` | API 호출 함수, 응답 타입 (백엔드 DTO와 같은 이름) |
| `src/pages` | MainPage, RegionPage, BuildingPage |
| `src/components` | SearchBox, RiskBadge, RegionCard, RiskTable, MonthlyChart, TradeTable, RentTable |
| `src/utils` | 금액 표시(15000 → "1억 5,000만"), 면적 구간 라벨, 등급별 색 |

- 서버 데이터는 TanStack Query로 관리하고 `staleTime`은 10분으로 둔다.
- 검색창은 300ms 디바운스, 2자 이상일 때만 호출한다.
- 등급 색은 색만으로 구분하지 않고 글자(안전/보통/주의/위험)를 함께 표시한다.
- 개발 때는 Vite proxy, 배포 때는 Nginx가 `/api`를 넘기므로 CORS 설정이 필요 없다.

## 14. 예외 처리와 에러 코드

모든 예외는 `@RestControllerAdvice`에서 `{ code, message }`로 바꾼다. 예상하지 못한 예외는 내용을 로그에만 남기고 사용자에게는 일반 메시지를 보여준다.

| 코드 | HTTP | 상황 |
| --- | --- | --- |
| `INVALID_PARAMETER` | 400 | 필수 파라미터 누락, 형식 오류 (예: keyword 1자, 잘못된 areaGroup) |
| `REGION_NOT_FOUND` | 404 | 없는 lawdCd |
| `BUILDING_NOT_FOUND` | 404 | 없는 건물 id |
| `UNAUTHORIZED` | 401 | 관리 API 토큰 누락·불일치 |
| `JOB_ALREADY_RUNNING` | 409 | 같은 Job이 실행 중 |
| `INTERNAL_ERROR` | 500 | 그 외 모든 오류 |

배치 내부 예외(`PublicApiAuthException`, `PublicApiLimitException`, `PublicApiTemporaryException`)는 클라이언트에서 구분해 던지고, 10.3의 규칙대로 처리한다.

## 15. 설정과 보안

비밀 값은 환경변수로만 주입한다. 로컬은 Windows 환경변수, 배포는 EC2의 `.env` 파일(Git에 올리지 않음)을 쓴다. 저장소에는 값 없는 `.env.example`만 둔다.

| 환경변수 | 용도 | 예시 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | local / prod | `prod` |
| `PUBLIC_DATA_KEY` | 공공데이터 인증키 (Decoding) | (비밀) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL 접속 | `jdbc:mysql://mysql:3306/jeonse` |
| `REDIS_HOST`, `REDIS_PORT` | Redis 접속 | `redis`, `6379` |
| `ADMIN_TOKEN` | 관리 API 토큰 | (비밀, 32자 이상 난수) |
| `BATCH_SCHEDULE_ENABLED` | 정기 수집 켜기 | local `false`, prod `true` |

- 인증키는 로그에 남기지 않는다. 요청 URI를 로그로 찍을 때 `serviceKey` 값을 `***`로 가린다.
- MySQL과 Redis 포트는 Docker 네트워크 안에서만 열고 EC2 외부에는 80번(웹)만 연다. SSH(22)는 내 IP만 허용한다.
- 관리 API는 `X-ADMIN-TOKEN` 헤더가 맞지 않으면 401을 돌려준다. Nginx에서 `/api/admin`을 외부에 막는 방법도 함께 쓸 수 있다.

## 16. 테스트 전략

면접에서 설명해야 하는 핵심 로직(정제, 매칭, 전세가율, 등급)은 단위 테스트로 확실히 막고, 나머지는 주요 흐름만 확인한다. 외부 API는 테스트에서 실제로 부르지 않고 저장된 XML 샘플을 쓴다.

| 종류 | 대상 | 확인할 케이스 |
| --- | --- | --- |
| 단위 | XML 파싱 (마포구 실제 샘플) | 공백 필드, 쉼표 금액, 월세 0, `갱신`, `A동`, 건축년도 공백 |
| 단위 | 정제 유틸 | `" "` → null, `"78,000"` → 78000, 지번 `0590-0004` → `590-4` |
| 단위 | 면적 구간 | 19.99, 20, 29.99, 30, 60, 60.01 |
| 단위 | 위험 등급 | 59.99, 60, 69.99, 70, 80, 105, null |
| 단위 | API 오류 분류 | 인증 오류 XML, 트래픽 초과 XML, 타임아웃 |
| 통합 | 수집 Job | 같은 샘플을 두 번 넣어도 행 수가 같음(멱등성), 해제 반영 |
| 통합 | 통계 Job | 제외 기준(해제, 월세, 갱신)이 평균에 안 들어감 |
| 웹 | 주요 API 3개 | 건물 상세, 위험 목록, 검색의 응답 형식과 404·400 |

테스트용 DB는 H2 대신 Docker의 MySQL을 쓴다. `ON DUPLICATE KEY UPDATE`가 MySQL 전용 문법이기 때문이다.

## 17. 배포와 CI/CD

EC2 한 대(Ubuntu, t3.small)에 Docker Compose로 4개 컨테이너를 올리고, Jenkins가 main 브랜치 push마다 배포한다. 자동화 전에 수동 배포를 먼저 성공시킨다.

| 컨테이너 | 이미지 | 포트 | 비고 |
| --- | --- | --- | --- |
| nginx | 직접 빌드 (React 포함) | 80 (외부) | `/api` → backend:8080, `try_files`로 SPA 라우팅 |
| backend | 직접 빌드 (멀티 스테이지, JRE 17) | 8080 (내부) | 프로필 prod |
| mysql | mysql:8 | 3306 (내부) | 볼륨에 데이터 보관 |
| redis | redis:7 | 6379 (내부) |  |

**Jenkins 파이프라인 단계**

1. Checkout: GitHub Webhook으로 시작한다.
2. Backend Test & Build: `./gradlew clean test bootJar`
3. Frontend Build: `npm ci && npm run build`
4. Docker Build & Push: backend, nginx 이미지를 Docker Hub에 올린다. 태그는 커밋 해시와 `latest`.
5. Deploy (main만): SSH로 EC2에 접속해 `docker compose pull && docker compose up -d`

**운영 메모**

- t3.small(2GB)에 MySQL까지 올리므로 스왑 2GB를 잡는다. Jenkins는 로컬 Docker나 별도 인스턴스에서 돌린다.
- 최초 배포 후 관리 API로 초기 적재(12개월)를 한 번 실행한다.
- 배포 중 잠깐 중단이 있다. 무중단 배포는 범위 밖이다.

## 18. 한계, 향후 개선, 남은 확인 사항

**한계**

- 호실별 가격이 아니라 같은 건물·면적대의 평균이다. 층과 향에 따른 차이는 반영하지 못한다.
- 한 지번에 동이 여러 개인 단지는 한 건물로 묶인다.
- 거래가 적은 건물은 근거 1\~2건으로 계산되거나 계산되지 않는다.
- 근저당, 선순위 보증금, 임대인 체납 같은 실제 위험 요소는 볼 수 없다.
- 위험 등급 기준은 서비스 자체 기준이다.

**향후 개선**

- 수도권 → 전국으로 확장 (호출량을 나눠 적재)
- 법인 매도·직거래 비율 같은 보조 지표 추가 (응답에 `slerGbn`, `dealingGbn`이 있다)
- 월세를 전세 환산가로 바꿔 표본 늘리기
- 관심 건물 등록과 전세가율 변화 알림
- 다세대·다가구: 선순위 보증금 정보가 없어 지금 방식으로는 어렵다는 점을 README에 적는다

**남은 확인 사항**

- [ ] 개발계정 일일 트래픽 한도 (마이페이지)
- [ ] 해제된 매매의 `cdealType` 실제 값
- [ ] 지번 표기가 두 API에서 같은 형식인지 (매칭률로 확인)
- [ ] 한 지번에 건물명이 여러 개인 건물 수
- [ ] 서울 전체에서 전세가율을 계산할 수 있는 (건물, 면적 구간) 비율 → README 수치

## 출처

- [국토교통부 오피스텔 매매 실거래가 자료 (공공데이터포털)](https://www.data.go.kr/data/15126464/openapi.do)
- [국토교통부 오피스텔 전월세 실거래가 상세 자료 (공공데이터포털)](https://www.data.go.kr/data/15126475/openapi.do)
- [세계일보, 전세사기 피해 수도권 다세대·오피스텔 집중 (2026-07-08)](https://www.segye.com/newsView/20260708520354)
- [더팩트, 전세사기 피해자 860건 추가 결정 (2025-06-01)](https://news.tf.co.kr/read/ogmeta/2210998.htm)
