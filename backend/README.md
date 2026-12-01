# E-Commerce Microservices Platform — Backend

A production-grade, event-driven Java microservices backend built with **Java 21 LTS**, **Spring Boot 4.1.3**, **Spring Cloud 2025.1.5**, **PostgreSQL**, **Redis**, **Elasticsearch**, **Apache Kafka**, **MinIO**, and **Keycloak**.

---

## 1. Prerequisites

| Tool | Requirement | Notes |
| --- | --- | --- |
| **Java** | **Java 21 LTS** | Built with `JAVA_HOME` pointing to JDK 21 (e.g., `C:\Users\PC\.jdks\ms-21.0.12` on Windows) |
| **Maven** | Included via **Maven Wrapper** (`3.3.4` / Maven `3.9.16`) | No global `mvn` installation required |
| **Docker** | Docker Desktop / Docker Engine + Compose v2 | Required for local infrastructure containers and Testcontainers |

---

## 2. Repository Structure

```text
backend/
├── pom.xml                                # Root multi-module reactor & pinned BOMs
├── mvnw / mvnw.cmd / .mvn/wrapper/        # Maven Wrapper (Maven 3.9.16)
├── README.md                              # Project overview & quick start
├── AGENTS.md                              # Engineering conventions & Definition of Done
├── IMPLEMENTATION_CHECKLIST.md            # Phased delivery tracker (Phases 1–6)
├── docs/                                  # Architecture, ADRs, API, ops, diagrams
├── shared/
│   ├── common-observability/              # Correlation ID, structured JSON logs, OTel/RFC 9457 helpers
│   ├── common-messaging/                  # DomainEventEnvelope<T> & outbox contracts
│   └── common-security-test/              # Mock JWT/OAuth2 test helpers (CUSTOMER/SELLER/SUPPORT/ADMIN)
├── services/
│   ├── api-gateway/                       # Reactive Spring Cloud Gateway edge & JWT validation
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
    ├── architecture-tests/                # ArchUnit rules (boundaries, DI, BigDecimal money)
    └── end-to-end-tests/                  # Cross-service integration & E2E test harness
```

---

## 3. Quick Start & Build Commands

### Windows (PowerShell)

```powershell
cd D:\data\Doc\.content\e-com\backend
$env:JAVA_HOME = "C:\Users\PC\.jdks\ms-21.0.12"

# Compile and run all unit & architecture tests across all modules
.\mvnw.cmd test

# Full verification lifecycle
.\mvnw.cmd verify
```

### Linux / macOS

```bash
cd backend
export JAVA_HOME=/path/to/jdk-21

./mvnw test
./mvnw verify
```

For environment setup, running individual services, and infrastructure dependencies, see [Local Development Guide](file:///d:/data/Doc/.content/e-com/backend/docs/development/local-development.md).

---

## 4. Phase Status

| Phase | Scope | Status |
| --- | --- | --- |
| **Phase 1** | Foundation: Root POM, Maven Wrapper, shared libraries, ArchUnit suite, 14 service skeletons, full architecture/ADR docs | **Completed (66 tests passing across 20 reactor projects)** |
| **Phase 2** | Core Identity, Customer, Catalog, Search, Inventory, Cart & Pricing implementations | Pending |
| **Phase 3** | Promotions, Order Checkout Saga, Payment & Outbox/Kafka flows | Pending |
| **Phase 4** | Shipping, Notifications, Reviews, Admin Backoffice & E2E Testcontainers suite | Pending |
| **Phase 5** | Docker Compose stack, Observability dashboards (Prometheus/Grafana/Loki/OTel), Hardening | Pending |
| **Phase 6** | Kubernetes/Helm charts, Performance/Load testing, Production readiness | Pending |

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
