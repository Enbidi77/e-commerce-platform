# Implementation Checklist (Phases 1–6)

This checklist tracks delivery progress across the E-Commerce Microservices Platform. Phase 1 items are updated against verified files and build results.

---

## Phase 1 — Platform Foundation, Architecture & Scaffolding

### 1.1 Build & Repository Foundation
- [x] Root `backend/pom.xml` (`com.ecommerce:ecommerce-platform:0.1.0-SNAPSHOT`) with Java 21 LTS, Spring Boot `4.1.3`, Spring Cloud `2025.1.5`, Resilience4j `2.4.0`, OpenTelemetry `1.62.0`, Testcontainers `2.0.5`, Springdoc `3.1.1`, MapStruct `1.6.3`, ArchUnit `1.5.1`, Spotless `3.12.0`
- [x] Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/*`) targeting Maven `3.9.16`
- [x] `.editorconfig`, `.gitignore`, `.env.example`

### 1.2 Shared Platform Modules (Non-Domain)
- [x] `shared/common-observability` (`CorrelationIdFilter`, `CorrelationConstants`, `MdcTaskDecorator`, `logback-spring.xml`, `TracingHelpers`, `ProblemDetailFactory` + 6 unit tests)
- [x] `shared/common-messaging` (`DomainEventEnvelope<T>`, `EventTopics`, `OutboxStatus`, `OutboxMessageContract`, `OutboxPublisher`, `InboxProcessedContract` + 3 unit tests)
- [x] `shared/common-security-test` (reusable OAuth2/JWT mock helpers for `CUSTOMER`, `SELLER`, `SUPPORT`, `ADMIN` + 7 unit tests)

### 1.3 Service Foundations (14 Bounded-Context Services)
- [x] `services/api-gateway` (port `8080`, Reactive gateway, Actuator probes, OAuth2 resource server baseline, correlation ID filter, Dockerfile, 5 tests)
- [x] `services/customer-service` (port `8081`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 4 tests)
- [x] `services/catalog-service` (port `8082`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 5 tests)
- [x] `services/inventory-service` (port `8083`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/cart-service` (port `8084`, feature-sliced packages, Redis config baseline, Dockerfile, 2 tests)
- [x] `services/pricing-service` (port `8085`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/promotion-service` (port `8086`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/order-service` (port `8087`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 4 tests)
- [x] `services/payment-service` (port `8089`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/shipping-service` (port `8090`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/notification-service` (port `8091`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/review-service` (port `8092`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 2 tests)
- [x] `services/search-service` (port `8093`, feature-sliced packages, Elasticsearch config baseline, Dockerfile, 2 tests)
- [x] `services/admin-service` (port `8094`, feature-sliced packages, Flyway `V1__baseline_schema_placeholder.sql`, Dockerfile, 4 tests)

### 1.4 Architecture & E2E Harnesses
- [x] `integration-tests/architecture-tests` (ArchUnit rules: no cross-service imports, layer isolation, constructor injection, no `Float`/`Double` for money + 9 tests)
- [x] `integration-tests/end-to-end-tests` (Module POM, `README.md`, and `E2EPlatformContractTest` + 1 test)

### 1.5 Architecture & Engineering Documentation
- [x] `backend/README.md` & `backend/AGENTS.md` & `backend/IMPLEMENTATION_CHECKLIST.md`
- [x] `docs/architecture/system-overview.md` (C4 Context & Container Mermaid diagrams)
- [x] `docs/architecture/service-boundaries.md` (responsibility & dependency matrices, monolith trade-offs)
- [x] `docs/architecture/communication-patterns.md` (Sync REST + Resilience4j, Kafka Outbox, Checkout Saga)
- [x] `docs/architecture/event-catalog.md` (Envelope schema & 13 v1 domain events)
- [x] `docs/architecture/data-ownership.md` (PostgreSQL/Redis/Elasticsearch/MinIO ownership matrix)
- [x] `docs/architecture/security-model.md` (Keycloak OAuth2/OIDC, RBAC, ownership, webhooks)
- [x] `docs/architecture/deployment-architecture.md` (Compose vs K8s/Helm, probes, migrations)
- [x] `docs/architecture/observability-and-slos.md` (OTel, Micrometer, Grafana/Loki, proposed SLOs)
- [x] `docs/architecture/architecture-decisions/ADR-001` through `ADR-005`
- [x] `docs/api/api-conventions.md`, `docs/development/local-development.md`, `docs/operations/reliability-and-recovery.md`, `docs/diagrams/checkout-saga.md`
- [x] Final Phase 1 build & test pass (`.\mvnw.cmd test`) verified across all 20 reactor projects (66 tests passing, 0 failures/errors/skipped)

---

## Phase 2 — Customer, Catalog, Search, Inventory, Cart & Pricing

- [ ] `customer-service`: Profile creation/lookup by Keycloak `sub`, address book CRUD, ownership enforcement
- [ ] `catalog-service`: Categories, products, SKUs, MinIO media pre-signed URLs, outbox (`ProductCreated`, `ProductUpdated`)
- [ ] `search-service`: Kafka consumers updating Elasticsearch `products` index, faceted search & autocomplete endpoints
- [ ] `inventory-service`: Atomic stock reservation/commit/release, idempotency, TTL expiration sweep, outbox (`InventoryReserved`, `InventoryReservationFailed`, `InventoryReleased`)
- [ ] `cart-service`: Redis cart operations, guest-to-user merge, catalog/pricing/inventory/promo integration
- [ ] `pricing-service`: Base prices, price rules, `BigDecimal` tax/quote endpoint

---

## Phase 3 — Promotions, Checkout Saga & Payments

- [ ] `promotion-service`: Campaign & coupon validation, usage limit enforcement, discount calculation
- [ ] `order-service`: Checkout Saga orchestrator (`POST /api/v1/orders` with `Idempotency-Key`), immutable order snapshots, compensation & stuck-saga recovery, outbox (`OrderPlaced`, `OrderConfirmed`, `OrderCancelled`)
- [ ] `payment-service`: Payment intents, gateway adapter, idempotency, HMAC webhook verification, refunds, outbox (`PaymentAuthorized`, `PaymentFailed`, `PaymentRefunded`)
- [ ] `api-gateway`: Full route table, rate limiting, Swagger aggregation, correlation ID & security filters

---

## Phase 4 — Fulfillment, Notifications, Reviews, Admin & E2E Tests

- [ ] `shipping-service`: `OrderConfirmed` consumer, carrier integration, tracking updates, webhook verification, outbox (`ShipmentCreated`, `ShipmentDelivered`)
- [ ] `notification-service`: Idempotent Kafka consumers, template rendering, email/SMS provider adapter, delivery audit
- [ ] `review-service`: Verified-purchase eligibility projection, review CRUD, moderation workflow
- [ ] `admin-service`: Backoffice endpoints (`ADMIN`/`SUPPORT`), operational audit log, refund/cancel orchestration
- [ ] `integration-tests/end-to-end-tests`: Testcontainers full checkout happy path & compensation E2E suite

---

## Phase 5 — Local Infrastructure Stack & Observability Hardening

- [ ] `docker-compose.yml` for PostgreSQL, Redis, Kafka (KRaft), Elasticsearch, MinIO, Keycloak (realm import), Prometheus, Grafana, Loki, OTel Collector
- [ ] Grafana dashboards (Gateway/Checkout Golden Signals, Outbox Lag, Kafka DLQ, JVM/HikariCP)
- [ ] Chaos / fault-injection & contract tests for DLQ replay and outbox recovery

---

## Phase 6 — Kubernetes / Helm, Performance & Production Readiness

- [ ] Helm charts per service with HPA, PodDisruptionBudgets, NetworkPolicies, and K8s probes
- [ ] Load testing (flash-sale inventory contention, checkout throughput, search p95 latency)
- [ ] Security audit, secret rotation runbooks, backup/restore drills
