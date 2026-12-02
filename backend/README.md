# E-Commerce Microservices Platform — Backend

A production-grade, event-driven Java microservices backend built with **Java 21 LTS**, **Spring Boot 4.1.3**, **Spring Cloud 2025.1.5**, **PostgreSQL 17**, **Redis 7**, **Elasticsearch 8**, **Apache Kafka 3.9 (KRaft)**, **MinIO**, and **Keycloak 26**.

---

## 1. Prerequisites

| Tool | Requirement | Notes |
| --- | --- | --- |
| **Java** | **Java 21 LTS** | Built with `JAVA_HOME` pointing to JDK 21 (e.g., `C:\Users\PC\.jdks\ms-21.0.12` on Windows) |
| **Maven** | Included via **Maven Wrapper** (`3.3.4` / Maven `3.9.16`) | No global `mvn` installation required |
| **Docker** | Docker Desktop / Docker Engine + Compose v2 | Required for local infrastructure stack (`infrastructure/compose/docker-compose.yml`) and Testcontainers |

---

## 2. Repository Structure

```text
backend/
├── pom.xml                                # Root multi-module reactor & pinned BOMs
├── mvnw / mvnw.cmd / .mvn/wrapper/        # Maven Wrapper (Maven 3.9.16)
├── .env.example                           # Local environment template (copy to .env)
├── README.md                              # Project overview & quick start
├── AGENTS.md                              # Engineering conventions & Definition of Done
├── IMPLEMENTATION_CHECKLIST.md            # Phased delivery tracker (Phases 1–6)
├── docs/                                  # Architecture, ADRs, API, ops, diagrams
├── infrastructure/
│   ├── compose/docker-compose.yml         # Local infra (core, search, storage, observability, all)
│   ├── database/init/                     # Multi-DB initialization SQL (customer_db..admin_db, keycloak_db)
│   ├── kafka/init-topics.sh               # Idempotent Kafka topic + .retry + .dlq creator
│   ├── keycloak/ecommerce-realm.json      # Realm, roles, OAuth2 clients, and dev test users
│   ├── monitoring/                        # OTel Collector, Prometheus, Loki, Grafana provisioning
│   └── scripts/                           # get-dev-token.{ps1,sh}, migrate-all.{ps1,sh}
├── shared/
│   ├── common-observability/              # Correlation ID, structured JSON logs, OTel/RFC 9457 helpers
│   ├── common-messaging/                  # DomainEventEnvelope<T>, EventTopics, outbox/inbox contracts
│   ├── common-security/                   # Keycloak JWT role/scope converters, CurrentUser, 401/403 ProblemDetail handlers
│   └── common-security-test/              # Mock JWT/OAuth2 test helpers (CUSTOMER/SELLER/SUPPORT/ADMIN)
├── services/
│   ├── api-gateway/                       # Reactive Spring Cloud Gateway edge, CORS, rate-limit, JWT validation
│   ├── customer-service/                  # Customer profiles & address book (Keycloak sub-linked)
│   ├── catalog-service/                   # Products, SKUs, categories, media keys
│   ├── inventory-service/                 # Stock levels, atomic reservations, TTL sweeps
│   ├── cart-service/                      # Redis-backed shopping carts
│   ├── pricing-service/                   # Price schedules & BigDecimal tax/price engine
│   ├── promotion-service/                 # Campaigns, coupons & discount rules
│   ├── order-service/                     # Checkout Saga orchestrator & immutable order snapshots
│   ├── payment-service/                   # Payment intents, authorizations, refunds & webhooks
│   ├── shipping-service/                  # Carrier labels, shipments & delivery tracking
│   ├── notification-service/              # Async email/SMS/push notifications
│   ├── review-service/                    # Ratings & verified-purchase reviews
│   ├── search-service/                    # Elasticsearch CQRS search projection
│   └── admin-service/                     # Backoffice operational aggregation & audit
└── integration-tests/
    ├── architecture-tests/                # ArchUnit rules (boundaries, DI, BigDecimal money, security hygiene)
    └── end-to-end-tests/                  # Cross-service integration & E2E test harness
```

---

## 3. Quick Start (Build, Local Infra & Auth)

### 3.1 Build & Test Everything (Standalone `test` Profile)

```powershell
cd D:\data\Doc\.content\e-com\backend
$env:JAVA_HOME = "C:\Users\PC\.jdks\ms-21.0.12"

# Check formatting and run all unit, security, and ArchUnit tests
.\mvnw.cmd spotless:check test
```

### 3.2 Start Local Infrastructure & Verify Auth

```powershell
# 1. Prepare local .env (first time only)
Copy-Item .env.example .env

# 2. Start Core Stack (PostgreSQL 17, Redis 7, Kafka KRaft + 27 topics, Keycloak 26 on :8088)
docker compose -f infrastructure/compose/docker-compose.yml up -d --wait

# 3. Verify all 12 PostgreSQL databases & Flyway baseline scripts
.\infrastructure\scripts\migrate-all.ps1

# 4. Acquire a local JWT from Keycloak (e.g., customer1 / admin1)
$TOKEN = .\infrastructure\scripts\get-dev-token.ps1 -Username customer1

# 5. Start API Gateway and a backend service in `local` profile (in separate terminals)
.\mvnw.cmd -pl services/api-gateway spring-boot:run "-Dspring-boot.run.profiles=local"
.\mvnw.cmd -pl services/customer-service spring-boot:run "-Dspring-boot.run.profiles=local"

# 6. Call protected endpoint through API Gateway (:8080)
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/customers/me" -Headers @{ Authorization = "Bearer $TOKEN" }
```

For optional Compose profiles (`search`, `storage`, `observability`, `all`), service port tables, and troubleshooting, see [Local Development Guide](file:///d:/data/Doc/.content/e-com/backend/docs/development/local-development.md).

---

## 4. Phase Status

| Phase | Scope | Status |
| --- | --- | --- |
| **Phase 1** | Architecture and project foundation (BOMs, wrapper, shared libs, 14 service skeletons, ArchUnit, ADRs) | **Completed** |
| **Phase 2** | Infrastructure & identity (Docker Compose, Postgres/Kafka/Redis/Keycloak, `common-security`, Gateway & service OAuth2 baseline) | **Completed** (96 tests passing across 21 reactor projects, live Compose/Keycloak/Gateway auth verified) |
| **Phase 3** | Core commerce (`catalog`, `customer`, `inventory`, `cart`, `pricing`, `search` sync) | Pending |
| **Phase 4** | Checkout & payments (`order`, `payment`, Saga orchestration, transactional outbox, mock provider) | Pending |
| **Phase 5** | Extended features (`promotion`, `shipping`, `notification`, `review`, `admin`, Testcontainers E2E) | Pending |
| **Phase 6** | Production readiness (dashboards, resilience/load tests, K8s/Helm, security/ops hardening) | Pending |

Track granular tasks in [IMPLEMENTATION_CHECKLIST.md](file:///d:/data/Doc/.content/e-com/backend/IMPLEMENTATION_CHECKLIST.md).

---

## 5. Architecture & Operations Index

- [System Overview](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/system-overview.md)
- [Service Boundaries](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/service-boundaries.md)
- [Communication Patterns & Checkout Saga](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/communication-patterns.md)
- [Event Catalog](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/event-catalog.md)
- [Data Ownership](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/data-ownership.md)
- [Security Model](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/security-model.md)
- [Deployment Architecture](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/deployment-architecture.md)
- [Observability & Proposed SLOs](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/observability-and-slos.md)
- [API Conventions](file:///d:/data/Doc/.content/e-com/backend/docs/api/api-conventions.md)
- [Reliability & Recovery](file:///d:/data/Doc/.content/e-com/backend/docs/operations/reliability-and-recovery.md)
- [Checkout Saga & State Machines](file:///d:/data/Doc/.content/e-com/backend/docs/diagrams/checkout-saga.md)
- [Architecture Decision Records (ADRs)](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/architecture-decisions/ADR-001-framework-and-java-version.md)
