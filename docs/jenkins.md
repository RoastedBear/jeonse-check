# Jenkins 설정 가이드

## 1. Jenkins를 Docker로 실행

EC2에서 아래 명령으로 Jenkins 컨테이너를 실행한다.

```bash
docker run -d \
  --name jenkins \
  --restart unless-stopped \
  -p 8081:8080 \
  -p 50000:50000 \
  -v jenkins_home:/var/jenkins_home \
  -v /var/run/docker.sock:/var/run/docker.sock \
  jenkins/jenkins:lts
```

> `-v /var/run/docker.sock` 마운트로 Jenkins 안에서 호스트 Docker를 사용한다.

초기 비밀번호 확인:
```bash
docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

브라우저에서 `http://<EC2_IP>:8081` 접속 후 초기 설정을 완료한다.

---

## 2. 필수 플러그인 설치

Jenkins 관리 → Plugin Manager → Available plugins에서 아래를 설치한다.

| 플러그인 | 용도 |
|---------|------|
| Pipeline | Declarative Pipeline 지원 |
| Git | GitHub 소스 체크아웃 |
| SSH Agent | EC2 SSH 배포 |
| Docker Pipeline | Docker build/push |
| JUnit | 테스트 결과 리포트 |
| GitHub Integration | Webhook 연동 |

---

## 3. Credentials 등록

Jenkins 관리 → Credentials → System → Global credentials → Add Credentials

| ID | 종류 | 값 |
|----|------|---|
| `dockerhub-credentials` | Username with password | Docker Hub 계정/비밀번호 |
| `ec2-ssh-key` | SSH Username with private key | ubuntu / EC2 pem 키 내용 붙여넣기 |
| `ec2-host` | Secret text | EC2 퍼블릭 IP 또는 도메인 |

---

## 4. Pipeline Job 생성

1. 새 Item → Pipeline 선택
2. Pipeline 섹션 → Definition: **Pipeline script from SCM**
3. SCM: Git, Repository URL: `https://github.com/<USERNAME>/jeonse-check.git`
4. Branch: `*/main`
5. Script Path: `Jenkinsfile`
6. 저장

---

## 5. GitHub Webhook 연결

GitHub 레포 → Settings → Webhooks → Add webhook

| 항목 | 값 |
|------|---|
| Payload URL | `http://<EC2_IP>:8081/github-webhook/` |
| Content type | `application/json` |
| Trigger | Just the push event |

Jenkins Job → Configure → **GitHub hook trigger for GITScm polling** 체크

---

## 6. 파이프라인 흐름 요약

```
push to main
    └─ Checkout
    └─ Backend Test & Build  (gradlew test + bootJar)
    └─ Frontend Build        (npm ci + npm run build)
    └─ Docker Build & Push   (커밋 해시 태그 + latest)
    └─ Deploy                (SSH → docker compose pull && up -d)
```

- `Deploy` 스테이지는 `main` 브랜치 push 때만 실행된다.
- Docker Hub 이미지 태그: `<commit-hash>` + `latest` 두 개를 함께 push한다.
- `Jenkinsfile`의 `IMAGE_BACKEND`, `IMAGE_FRONTEND`에 실제 Docker Hub 사용자명을 입력해야 한다.
