# EC2 수동 배포 절차

Ubuntu 22.04, t3.small 기준. 명령어는 복사해서 바로 쓸 수 있도록 작성했다.

---

## 1. EC2 인스턴스 준비

### 보안 그룹 설정
| 유형 | 프로토콜 | 포트 | 소스 |
|------|---------|------|------|
| SSH | TCP | 22 | 내 IP만 (`x.x.x.x/32`) |
| HTTP | TCP | 80 | 0.0.0.0/0, ::/0 |

### Windows PowerShell에서 SSH 접속 (pem 파일 권한 포함)

```powershell
# pem 파일 권한 설정 (최초 1회)
icacls "C:\path\to\jeonse-key.pem" /inheritance:r /grant:r "$env:USERNAME:(R)"

# SSH 접속
ssh -i "C:\path\to\jeonse-key.pem" ubuntu@<EC2_PUBLIC_IP>
```

---

## 2. EC2 초기 설정

```bash
# 패키지 업데이트
sudo apt-get update && sudo apt-get upgrade -y

# 스왑 2GB 설정 (t3.small 메모리 부족 방지)
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

---

## 3. Docker & Docker Compose 설치

```bash
# Docker 설치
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

## 4. Docker Hub에 이미지 Push (로컬 PC에서)

```bash
# 로컬에서: 이미지 빌드 & 태그
docker build -t <DOCKERHUB_USERNAME>/jeonse-backend:latest ./backend
docker build -t <DOCKERHUB_USERNAME>/jeonse-frontend:latest ./frontend

# Docker Hub 로그인 & Push
docker login
docker push <DOCKERHUB_USERNAME>/jeonse-backend:latest
docker push <DOCKERHUB_USERNAME>/jeonse-frontend:latest
```

---

## 5. EC2에서 배포

```bash
# 프로젝트 디렉터리 생성
mkdir -p ~/jeonse-check && cd ~/jeonse-check

# .env 파일 생성 (실제 값으로 채울 것)
cat > .env << 'EOF'
MYSQL_ROOT_PASSWORD=<strong_root_password>
DB_USERNAME=jeonse
DB_PASSWORD=<strong_db_password>
PUBLIC_DATA_KEY=<국토교통부_API_Decoding_키>
ADMIN_TOKEN=<strong_admin_token>
BATCH_SCHEDULE_ENABLED=true
EOF

# docker-compose.yml 가져오기 (GitHub에서)
curl -o docker-compose.yml \
  https://raw.githubusercontent.com/<GITHUB_USERNAME>/jeonse-check/main/docker-compose.yml

# docker-compose.yml의 build 섹션을 Docker Hub 이미지로 교체
# backend.build → image: <DOCKERHUB_USERNAME>/jeonse-backend:latest
# frontend.build → image: <DOCKERHUB_USERNAME>/jeonse-frontend:latest
# (sed 또는 직접 편집)
sed -i 's|build:|# build:|g' docker-compose.yml
sed -i 's|context:.*||g; s|dockerfile:.*||g' docker-compose.yml
# 또는 직접 vi docker-compose.yml 로 수정 후 image: 항목 추가

# 컨테이너 실행
docker compose up -d

# 로그 확인
docker compose logs -f backend
```

---

## 6. 초기 데이터 적재

서비스가 뜬 뒤 Admin API로 수동 적재한다.

```bash
# 최근 12개월 서울 전체 매매 수집
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"trade","fromYm":"202401","toYm":"202412"}'

# 최근 12개월 서울 전체 전월세 수집
curl -X POST http://localhost/api/admin/collect \
  -H "X-ADMIN-TOKEN: <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"job":"rent","fromYm":"202401","toYm":"202412"}'
```

> 수집이 끝나면 CollectScheduler가 자동으로 통계 Job을 실행한다.

---

## 7. 업데이트 배포

```bash
# 새 이미지 pull 후 재시작
docker compose pull
docker compose up -d
```

---

## 체크리스트

- [ ] 보안 그룹 SSH 포트를 내 IP로만 제한
- [ ] `.env` 파일에 실제 비밀 값 입력 (기본값·공백 없이)
- [ ] Docker Hub에 이미지 push 완료
- [ ] `docker compose logs backend`에서 "Started JeonseCheckApplication" 확인
- [ ] `http://<EC2_IP>/api/regions` 응답 확인
- [ ] 초기 데이터 적재 후 `http://<EC2_IP>/` 화면 확인
