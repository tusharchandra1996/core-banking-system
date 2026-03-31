# Core Banking System

A production-grade **microservices** banking platform built with **Java 17**, **Spring Boot 3.2**, **Kafka**, **PostgreSQL**, and **Redis** — deployed on **Kubernetes**.

---

## Architecture Overview

```
                        ┌─────────────────────────────────────────────┐
  Client (Browser/App)  │               API Gateway :8080              │
        ──────────────► │  Spring Cloud Gateway + JWT Auth Filter      │
                        └──────┬───────────┬──────────┬───────────────┘
                               │           │          │           │
                        ┌──────▼───┐ ┌─────▼────┐ ┌──▼──────┐ ┌──▼──────────┐
                        │ Account  │ │Txn Svc   │ │ Audit   │ │ Payment     │
                        │ :8081    │ │ :8082    │ │ Svc     │ │ Svc :8084   │
                        │ CRUD +   │ │ Deposit/ │ │ :8083   │ │ Stripe /    │
                        │ Kafka ▶  │ │ Withdraw/│ │ Kafka ◀ │ │ PayPal CB   │
                        │ Producer │ │ Transfer │ │Consumer │ │ Resilience4j│
                        │          │ │ Saga Orch│ │         │ │             │
                        └──────────┘ └──────────┘ └─────────┘ └─────────────┘
                               │           │
                        ┌──────▼───────────▼──────┐
                        │     Apache Kafka         │
                        │  account-events          │
                        │  transaction-events      │
                        └──────────────────────────┘
```

---

## Microservices

| Service             | Port | Description                                        |
|---------------------|------|----------------------------------------------------|
| `api-gateway`       | 8080 | Spring Cloud Gateway — routes, auth, rate limiting |
| `account-service`   | 8081 | Account lifecycle (create/update/list) + Kafka     |
| `transaction-service` | 8082 | Deposits, withdrawals, transfers + Saga Orchestration |
| `audit-service`     | 8083 | Kafka consumer → immutable audit log store         |
| `payment-service`   | 8084 | External gateway (Stripe/PayPal) + Circuit Breaker |

---

## Tech Stack

| Concern              | Technology                          |
|----------------------|-------------------------------------|
| Language             | Java 17                             |
| Framework            | Spring Boot 3.2.0                   |
| API Gateway          | Spring Cloud Gateway 2023.0.0       |
| Persistence          | Spring Data JPA + PostgreSQL 15     |
| Messaging            | Apache Kafka (spring-kafka)         |
| Caching / Rate-limit | Redis 7                             |
| Security             | Spring Security + OAuth2 JWT (Keycloak) |
| Fault Tolerance      | Resilience4j (CB + Retry)           |
| API Docs             | SpringDoc OpenAPI / Swagger UI      |
| Containerisation     | Docker (multi-stage builds)         |
| Orchestration        | Kubernetes                          |
| Testing              | JUnit 5, Mockito, Testcontainers    |

---

## Project Structure

```
core-banking-system/
├── pom.xml                          # Parent POM
├── docker-compose.yml               # Local dev stack
├── k8s/                             # Shared K8s resources
│   ├── namespace.yaml
│   ├── postgresql.yaml
│   ├── kafka.yaml
│   └── redis.yaml
├── account-service/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── k8s/deployment.yaml
│   └── src/
│       ├── main/java/com/banking/account/
│       │   ├── AccountServiceApplication.java
│       │   ├── controller/AccountController.java
│       │   ├── service/AccountService.java
│       │   ├── repository/AccountRepository.java
│       │   ├── entity/Account.java
│       │   ├── dto/{AccountRequest,AccountResponse,AccountEvent}.java
│       │   ├── kafka/AccountEventProducer.java
│       │   ├── config/{KafkaConfig,SecurityConfig,JwtRoleConverter,OpenApiConfig}.java
│       │   └── exception/{AccountNotFoundException,GlobalExceptionHandler,...}.java
│       └── test/java/com/banking/account/
│           ├── AccountServiceTest.java       (unit)
│           └── AccountIntegrationTest.java   (Testcontainers)
├── transaction-service/
│   └── src/main/java/com/banking/transaction/
│       ├── service/TransactionService.java
│       ├── service/SagaOrchestrationService.java  ← Saga pattern
│       └── service/AccountServiceClient.java      ← inter-service HTTP
├── audit-service/
│   └── src/main/java/com/banking/audit/
│       └── kafka/AuditEventConsumer.java          ← Kafka consumer
├── payment-service/
│   └── src/main/java/com/banking/payment/
│       ├── service/GatewayClient.java             ← Strategy interface
│       ├── service/StripeGatewayClient.java
│       └── service/PayPalGatewayClient.java
└── api-gateway/
    └── src/main/java/com/banking/gateway/
        ├── filter/AuthenticationFilter.java       ← JWT propagation
        ├── filter/RequestLoggingFilter.java
        ├── config/GatewayConfig.java              ← IP rate limiter
        └── controller/FallbackController.java
```

---

## Quick Start — Local (Docker Compose)

```bash
# 1. Clone and build
cd core-banking-system

# 2. Start all services
docker-compose up -d

# 3. Check health
curl http://localhost:8080/actuator/health
```

## Quick Start — Run Services Locally (No Docker/K8s for app containers)

Start only infrastructure (Postgres/Kafka/Redis/Keycloak), then run each microservice from Maven.

```bash
# from project root
docker-compose up -d postgres-account postgres-transaction postgres-audit postgres-payment zookeeper kafka redis keycloak

# run services in separate terminals
mvn -pl account-service -am spring-boot:run
mvn -pl transaction-service -am spring-boot:run
mvn -pl audit-service -am spring-boot:run
mvn -pl payment-service -am spring-boot:run
mvn -pl api-gateway -am spring-boot:run
```

Local defaults now use `localhost` service URLs:
- `api-gateway` -> `http://localhost:8081|8082|8083|8084`
- `transaction-service` -> `http://localhost:8081`
- JWT issuer default -> `http://localhost:8180/realms/banking`

### Service URLs

| Service            | URL                                        |
|--------------------|--------------------------------------------|
| API Gateway        | http://localhost:8080                      |
| Account Swagger    | http://localhost:8081/swagger-ui.html      |
| Transaction Swagger| http://localhost:8082/swagger-ui.html      |
| Audit Swagger      | http://localhost:8083/swagger-ui.html      |
| Payment Swagger    | http://localhost:8084/swagger-ui.html      |
| Kafka UI           | http://localhost:9090                      |
| Keycloak Admin     | http://localhost:8180 (admin / admin)      |

---

## Quick Start — Kubernetes

```bash
# 1. Create namespace and shared config
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/postgresql.yaml
kubectl apply -f k8s/kafka.yaml
kubectl apply -f k8s/redis.yaml

# 2. Deploy services (wait for infra to be ready)
kubectl apply -f account-service/k8s/deployment.yaml
kubectl apply -f transaction-service/k8s/deployment.yaml
kubectl apply -f audit-service/k8s/deployment.yaml
kubectl apply -f payment-service/k8s/deployment.yaml
kubectl apply -f api-gateway/k8s/deployment.yaml

# 3. Verify
kubectl get pods -n banking
kubectl get svc -n banking
```

---

## REST API Examples

### Account Service

```bash
# Create account
POST http://localhost:8080/api/v1/accounts
Authorization: Bearer <jwt>
{
  "customerName": "John Doe",
  "email": "john@example.com",
  "balance": 5000.00,
  "accountType": "SAVINGS"
}

# Get account
GET http://localhost:8080/api/v1/accounts/{id}
```

### Transaction Service

```bash
# Deposit
POST http://localhost:8080/api/v1/transactions/deposit
{ "accountId": "...", "amount": 1000.00, "description": "Salary" }

# Withdrawal
POST http://localhost:8080/api/v1/transactions/withdraw
{ "accountId": "...", "amount": 200.00 }

# Transfer (triggers Saga)
POST http://localhost:8080/api/v1/transactions/transfer
{ "accountId": "...", "targetAccountId": "...", "amount": 500.00 }
```

### Payment Service

```bash
# Initiate payment (Stripe)
POST http://localhost:8080/api/v1/payments
{
  "accountId": "...",
  "amount": 99.99,
  "currency": "USD",
  "gateway": "STRIPE",
  "externalReference": "order-001"
}

# Refund
POST http://localhost:8080/api/v1/payments/{id}/refund
```

### Audit Service

```bash
# Query audit trail for an account
GET http://localhost:8080/api/v1/audit/entity/{accountId}?entityType=ACCOUNT

# Query by date range
GET http://localhost:8080/api/v1/audit/date-range?from=2026-01-01T00:00:00&to=2026-12-31T23:59:59
```

---

## Running Tests

```bash
# All unit tests
mvn test

# Integration tests (requires Docker for Testcontainers)
mvn verify

# Specific service
mvn test -pl account-service
```

---

## Security

- All endpoints (except `/actuator/health`, `/v3/api-docs/**`) require a **Bearer JWT** token.
- Tokens are issued by **Keycloak** at `http://localhost:8180/realms/banking` for local runs (Docker/K8s can override via `JWT_ISSUER_URI`).
- Roles extracted from the `realm_access.roles` JWT claim: `ADMIN`, `TELLER`, `CUSTOMER`, `AUDITOR`.
- The API Gateway validates the JWT and propagates `X-User-ID` and `X-User-Roles` headers downstream.

---

## Key Design Patterns

| Pattern                  | Where applied                                      |
|--------------------------|----------------------------------------------------|
| Saga Orchestration       | `SagaOrchestrationService` in transaction-service  |
| Circuit Breaker          | payment-service (Resilience4j) + API Gateway       |
| Event-Driven Architecture| Kafka producers (account/transaction) → audit consumer |
| Strategy Pattern         | `GatewayClient` (Stripe/PayPal) in payment-service |
| Rate Limiting            | Redis-backed limiter in API Gateway                |
| Immutable Audit Log      | `@Immutable` JPA entity in audit-service           |

