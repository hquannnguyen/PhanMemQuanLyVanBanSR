# =============================================================================
# Dockerfile – DSEMS Backend (multi-stage)
# Stage 1: Build JAR với Maven
# Stage 2: Run JRE slim image
# =============================================================================

# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder

WORKDIR /app

# Copy pom.xml trước để tận dụng Docker layer cache
# (chỉ re-download dependencies khi pom.xml thay đổi)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source và build
COPY src ./src
RUN mvn clean package -DskipTests -B

# ── Stage 2: Runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

# Install Tesseract OCR and languages (eng, vie)
RUN apk add --no-cache \
    tesseract-ocr \
    tesseract-ocr-data-eng \
    tesseract-ocr-data-vie

# Security: không chạy với root
RUN addgroup -S dsems && adduser -S dsems -G dsems

WORKDIR /app

# Copy JAR từ stage build
COPY --from=builder /app/target/dsems-backend-*.jar app.jar

# Thư mục lưu file upload
RUN mkdir -p /app/uploads && chown dsems:dsems /app/uploads

USER dsems

EXPOSE 8080

# JVM tuning nhỏ cho container
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
