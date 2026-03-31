FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /build
COPY pom.xml .
COPY transaction-service/pom.xml transaction-service/
RUN mvn dependency:go-offline -pl transaction-service -am -q
COPY transaction-service/src transaction-service/src
RUN mvn package -pl transaction-service -am -DskipTests -q

FROM eclipse-temurin:17-jre-alpine
LABEL maintainer="banking-team@example.com"
LABEL service="transaction-service"
RUN addgroup -S banking && adduser -S banking -G banking
USER banking
WORKDIR /app
COPY --from=builder /build/transaction-service/target/transaction-service-*.jar app.jar
EXPOSE 8082
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8082/actuator/health || exit 1
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]

