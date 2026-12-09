# Oracle Cloud ARM 서버 배포 절차

Oracle Cloud Ampere A1(ARM64, Ubuntu 22.04) 기준. 명령어는 복사해서 바로 쓸 수 있도록 작성했다.

---

## 1. 인스턴스 준비

### OCI Security List에서 포트 허용

OCI 콘솔 → Networking → Virtual Cloud Networks → 해당 VCN → Security Lists → Default Security List → Add Ingress Rules:

| 소스 CIDR | 프로토콜 | 대상 포트 | 용도 |
|----------|---------|---------|------|
| 0.0.0.0/0 | TCP | 80 | HTTP |
| 내 IP/32 | TCP | 22 | SSH |

> OCI는 보안 그룹 외에 iptables도 별도로 설정해야 한다.

### SSH 접속

```bash
ssh -i /path/to/private-key.pem ubuntu@129.154.62.142
```

---

## 2. 초기 서버 설정

```bash
# 패키지 업데이트
sudo apt-get update && sudo apt-get upgrade -y

# 스왑 2GB 설정
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# iptables 80 포트 허용 (OCI Security List와 별개로 필요)
sudo iptables -I INPUT -p tcp --dport 80 -j ACCEPT
```

---

## 3. Docker & Docker Compose 설치

```bash
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] \
  https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin

# ubuntu 사용자에게 Docker 권한 부여 (재로그인 필요)
sudo usermod -aG docker ubuntu
```

---

## 4. 프로젝트 클론 및 환경 설정

```bash
git clone https://github.com/<GITHUB_USERNAME>/jeonse-check.git
cd jeonse-check

# .env 작성 (.env.example 참고, 실제 값으로 채울 것)
cp .env.example .env
vi .env
```

`.env` 필수 항목:

```
MYSQL_ROOT_PASSWORD=<strong_root_password>
DB_USERNAME=jeonse
DB_PASSWORD=<strong_db_password>
PUBLIC_DATA_KEY=<국토교통부_API_Decoding_키>
ADMIN_TOKEN=<strong_admin_token>
BATCH_SCHEDULE_ENABLED=true
```

---

## 5. 빌드 및 실행

서버에서 직접 빌드한다. ARM64 호환 이미지(`eclipse-temurin:17-jre`, `gradle:8.14-jdk17`)를 사용하므로 별도 설정이 필요 없다.

```bash
# 빌드 & 컨테이너 실행
docker compose up -d --build

# 로그 확인
docker compose logs -f backend
# "Started JeonseCheckApplication" 메시지 확인
```

---

## 6. 초기 데이터 적재

서비스가 뜬 뒤 Admin API로 수동 적재한다.

```bash
# 서울 12개월 매매 수집
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"trade","fromYm":"202512","toYm":"202611"}'

# 서울 12개월 전월세 수집
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"rent","fromYm":"202512","toYm":"202611"}'

# 통계 Job (전세가율·위험 등급 계산)
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"stat"}'
```

ARM 서버 실측 소요 시간 (API 호출 포함):
- 전월세 93,447건: 약 1분 37초
- 매매 12,363건: 약 26초

---

## 7. 업데이트 배포

```bash
cd ~/jeonse-check
git pull origin main
docker compose up -d --build
```

---

## 체크리스트

- [ ] OCI Security List에 TCP 80 Ingress Rule 추가
- [ ] `sudo iptables -I INPUT -p tcp --dport 80 -j ACCEPT` 실행
- [ ] `.env`에 실제 비밀 값 입력 (기본값·공백 없이)
- [ ] `docker compose logs backend`에서 "Started JeonseCheckApplication" 확인
- [ ] `http://129.154.62.142/api/regions` 응답 확인
- [ ] 초기 데이터 적재 후 `http://129.154.62.142/` 화면 확인
