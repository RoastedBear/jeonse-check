# ── 1단계: Gradle 빌드 ─────────────────────────────────────────────
FROM gradle:8.14-jdk17 AS builder
WORKDIR /app

# 의존성 캐시 레이어
COPY build.gradle settings.gradle ./
RUN gradle dependencies --no-daemon -q 2>/dev/null || true

COPY src ./src
RUN gradle bootJar --no-daemon -x test

# ── 2단계: JRE 실행 이미지 ───────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=builder /app/build/libs/jeonse-check-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "-Dspring.profiles.active=prod", "app.jar"]
