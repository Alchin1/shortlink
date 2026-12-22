# syntax=docker/dockerfile:1

# 1) Build the React frontend
FROM node:24-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# 2) Build the Spring Boot jar (the frontend is packaged as static content)
FROM maven:3.10.0-eclipse-temurin-27 AS backend
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
COPY --from=frontend /app/frontend/dist frontend/dist
RUN mvn -q -B -DskipTests package

# 3) Minimal runtime image, running as an unprivileged user
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S shortlink && adduser -S shortlink -G shortlink
WORKDIR /app
COPY --from=backend /app/target/shortlink-*.jar app.jar
USER shortlink
EXPOSE 8080
# Tuned for small (512 MB) containers.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT:-8080}/actuator/health" | grep -q UP || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
