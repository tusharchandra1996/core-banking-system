# ── Build Stage ──────────────────────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /build

# Copy parent POM
COPY pom.xml .
COPY account-service/pom.xml account-service/

# Download dependencies (cache layer)
RUN mvn dependency:go-offline -pl account-service -am -q

# Copy source and build
COPY account-service/src account-service/src
RUN mvn package -pl account-service -am -DskipTests -q

# ── Runtime Stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine
LABEL maintainer="banking-team@example.com"
LABEL service="account-service"

RUN addgroup -S banking && adduser -S banking -G banking
USER banking

WORKDIR /app
COPY --from=builder /build/account-service/target/account-service-*.jar app.jar

EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8081/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]

