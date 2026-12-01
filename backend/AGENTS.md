# AGENTS.md — Engineering Conventions & Guardrails

This file defines mandatory conventions for all engineers and coding agents working in `backend/`.

---

## 1. Technology Baseline

- **Language**: Java 21 LTS (`<java.version>21</java.version>`)
- **Build**: Maven Wrapper (`./mvnw` / `.\mvnw.cmd`) targeting Maven `3.9.16`
- **Framework**: Spring Boot `4.1.3` + Spring Cloud `2025.1.5`
- **Root Coordinates**: `com.ecommerce:ecommerce-platform:0.1.0-SNAPSHOT`
- **Boot 4 Notes**:
  - Use `spring-boot-starter-webmvc` / `spring-boot-starter-webmvc-test` for servlet services.
  - `api-gateway` uses `spring-cloud-starter-gateway-server-webflux`.
  - AOP uses `spring-boot-starter-aspectj`.
  - Jackson 3 uses `tools.jackson.databind.ObjectMapper` (annotations remain `com.fasterxml.jackson.annotation.*`).

---

## 2. Repository & Package Structure (Feature-Sliced DDD)

### 2.1 Module Rules
- **No cross-service dependencies**: A service POM (`backend/services/<service>/pom.xml`) may depend **only** on approved platform BOM starters and shared infrastructure modules (`common-observability`, `common-messaging`, `common-security-test` in test scope). Never depend on another service module.
- **No shared domain/JPA library**: Shared modules must never contain JPA `@Entity` classes or business logic.

### 2.2 Package Layout per Service
Base package: `com.ecommerce.<pkg>` (e.g., `com.ecommerce.order`, `com.ecommerce.catalog`, `com.ecommerce.gateway`).

Inside each service, organize code by **feature slice**, not global `controllers/` + `services/` + `repositories/` buckets:

```text
com.ecommerce.<pkg>/
├── <Service>Application.java
├── <feature>/
│   ├── api/              # REST controllers, request/response DTOs, MapStruct mappers
│   ├── application/      # Application services / use-case handlers, @Transactional boundaries
│   ├── domain/           # Entities, value objects, domain exceptions, repository interfaces
│   └── infrastructure/   # JPA repositories, Kafka outbox/consumers, external HTTP clients
└── shared/
    ├── configuration/    # Spring Security, OpenAPI, Resilience4j, Jackson, client config
    └── exception/        # Service-specific exceptions mapped to RFC 9457 Problem Details
```

### 2.3 Dependency, Layer & Coding Rules (Enforced by ArchUnit)
- **Constructor injection only**: Never use `@Autowired` field injection (`noFieldInjection`).
- **Layer boundaries**: `..domain..` must not depend on `..api..`, `..infrastructure..`, `org.springframework.web..`, or `jakarta.servlet..`; `..application..` must not depend on `..api..` or `jakarta.servlet..`; `..api..` must not depend on `..infrastructure..`.
- **No standard streams / JUL / Joda-Time**: Use SLF4J (`noStandardStreams`, `noJavaUtilLogging`) and `java.time.*` (`noJodaTime`).
- **Shared module purity**: `com.ecommerce.common..` must never depend on `jakarta.persistence..` or service packages.

---

## 3. Monetary & Precision Rule (Zero Tolerance)

- **Always use `java.math.BigDecimal`** (paired with an ISO-4217 currency code) for prices, taxes, discounts, totals, refunds, and ledger amounts.
- **Never use `float`, `double`, `Float`, or `Double`** in monetary domain, API, or messaging packages (enforced by ArchUnit in `integration-tests/architecture-tests`).
- Database columns for money must use `NUMERIC(19, 4)` / `DECIMAL(19, 4)` + `VARCHAR(3)` currency.

---

## 4. API Error Handling: RFC 9457 Problem Details

- Every `4xx`/`5xx` error response must return `application/problem+json` via Spring `ProblemDetail` and `common-observability` error helpers.
- Include `type`, `title`, `status`, `detail`, `instance`, `correlationId`, `timestamp`, and `errorCode`.
- Never leak stack traces, SQL errors, or internal secrets in API responses.

---

## 5. Messaging, Transactional Outbox & Idempotency

1. **No dual-writes**: State changes that emit domain events (`OrderPlaced`, `OrderConfirmed`, `OrderCancelled`, `PaymentAuthorized`, `InventoryReserved`, etc.) must persist the domain aggregate and an `outbox_events` row in the **same local database transaction**.
2. **Canonical Envelope**: All Kafka messages use `DomainEventEnvelope<T>` from `common-messaging` (`eventId`, `eventType`, `eventVersion`, `occurredAt`, `producer`, `correlationId`, `causationId`, `aggregateId`, `payload`) partitioned by `aggregateId`.
3. **Idempotent Consumers**: Deduplicate by `eventId` in a local `processed_events` table or via idempotent state transitions; route poison-pill messages to `<topic>.dlq` (`EventTopics.dlqOf(topic)`).
4. **Idempotent Mutating APIs**: Checkout (`POST /api/v1/orders`), payment commands, and internal Saga commands require `Idempotency-Key` with request-hash conflict detection.

---

## 6. Security Rules

- **Defense-in-Depth**: Every service validates Keycloak JWTs as an OAuth2 Resource Server; never trust unverified user headers from downstream callers.
- **RBAC + Ownership**: Use `@PreAuthorize` for roles (`CUSTOMER`, `SELLER`, `SUPPORT`, `ADMIN`) **and** verify resource ownership (`jwt.getSubject()` matches owner) inside application/domain logic.
- **Webhooks**: Payment and carrier webhooks must verify cryptographic HMAC signatures and timestamps before mutating state.
- **No hardcoded production secrets**: Use environment variable placeholders in `application.yml` and keep `.env` files out of Git.

---

## 7. Testing & Definition of Done

A change is **not done** until all of the following pass:
1. **Unit tests** covering domain invariants, state transitions, and edge cases (no empty `assertTrue(true)` placeholders).
2. **Security boundary tests** using `shared/common-security-test` verifying 401/403 behavior across `CUSTOMER`, `SELLER`, `SUPPORT`, `ADMIN` roles.
3. **Architecture checks** (`integration-tests/architecture-tests`) passing with zero violations.
4. **Full reactor verification**: `.\mvnw.cmd test` (Windows) / `./mvnw test` (Unix) exits `0` with Java 21 LTS.
5. **Documentation & Flyway alignment**: New endpoints, events, config properties, or schema migrations are reflected in `backend/docs/` and `backend/IMPLEMENTATION_CHECKLIST.md`.
