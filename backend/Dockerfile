# Shared Dockerfile for all backend microservices.
# Build arg SERVICE_NAME selects which Gradle subproject to build.
# Usage: docker build --build-arg SERVICE_NAME=auth-service -t auth-service .

ARG SERVICE_NAME

# ── Build stage ────────────────────────────────────────────────────────────────
FROM gradle:8.5-jdk17-alpine AS build

ARG SERVICE_NAME
WORKDIR /app

# Copy Gradle wrapper and root build files first (layer cache)
COPY gradlew gradlew.bat settings.gradle.kts build.gradle.kts ./
COPY gradle gradle

# Copy only the target service source to maximise layer caching
COPY ${SERVICE_NAME}/build.gradle.kts ${SERVICE_NAME}/build.gradle.kts
COPY ${SERVICE_NAME}/src              ${SERVICE_NAME}/src

RUN gradle :${SERVICE_NAME}:build -x test --no-daemon --parallel

# ── Runtime stage ──────────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

ARG SERVICE_NAME
WORKDIR /app

COPY --from=build /app/${SERVICE_NAME}/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
