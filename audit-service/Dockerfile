FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /build
COPY pom.xml .
COPY audit-service/pom.xml audit-service/
RUN mvn dependency:go-offline -pl audit-service -am -q
COPY audit-service/src audit-service/src
RUN mvn package -pl audit-service -am -DskipTests -q

FROM eclipse-temurin:17-jre-alpine
LABEL maintainer="banking-team@example.com"
LABEL service="audit-service"
RUN addgroup -S banking && adduser -S banking -G banking
USER banking
WORKDIR /app
COPY --from=builder /build/audit-service/target/audit-service-*.jar app.jar
EXPOSE 8083
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8083/actuator/health || exit 1
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]

