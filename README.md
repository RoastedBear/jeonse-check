# 오피스텔 전세가율 서비스

서울 오피스텔 매매·전세 실거래(국토교통부 공공 API)를 매일 수집해, 건물·면적 구간별 전세가율과 깡통전세 위험 등급을 보여주는 웹 서비스.

> 배포 주소: TODO
> 스크린샷: TODO

---

## 로컬 실행 방법 (임시 — T14에서 다시 씀)

```powershell
# 1. MySQL, Redis 컨테이너 시작
docker compose -f docker-compose.dev.yml up -d

# 2. 환경변수 설정 (PowerShell)
$env:PUBLIC_DATA_KEY = "발급받은_디코딩키"

# 3. 백엔드 실행
cd backend
.\gradlew.bat bootRun

# 4. 프론트엔드 실행 (T7 이후)
cd frontend
npm run dev
```
