# Implementation Checklist (Phases 1–6)

This checklist tracks delivery progress across the E-Commerce Microservices Platform. Items are marked `[x]` only after verification against files and automated checks on disk.

---

## Phase 1 — Architecture & Project Foundation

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
- [x] `backend/README.md`, `backend/AGENTS.md`, `backend/IMPLEMENTATION_CHECKLIST.md`
- [x] `docs/architecture/` (`system-overview.md`, `service-boundaries.md`, `communication-patterns.md`, `event-catalog.md`, `data-ownership.md`, `security-model.md`, `deployment-architecture.md`, `observability-and-slos.md`, `ADR-001`–`ADR-005`)
- [x] `docs/api/api-conventions.md`, `docs/development/local-development.md`, `docs/operations/reliability-and-recovery.md`, `docs/diagrams/checkout-saga.md`
- [x] Final Phase 1 build & test pass (`.\mvnw.cmd spotless:check test` — 66/66 tests across 20 reactor projects)

---

## Phase 2 — Infrastructure & Identity

- [x] `infrastructure/compose/docker-compose.yml` with healthchecks, persistent volumes, `ecommerce-net`, and Compose profiles (default core, `search`, `storage`, `observability`, `all`)
- [x] PostgreSQL 17 isolated databases (`customer_db`..`admin_db`, `keycloak_db`) via `infrastructure/database/init/01-create-databases.sql`
- [x] Redis 7, Apache Kafka 3.9 (KRaft) + `kafka-init` (`infrastructure/kafka/init-topics.sh` creating 27 topics), Elasticsearch 8 (`search`), MinIO (`storage`), and Observability stack (`otel-collector`, `prometheus`, `loki`, `grafana`)
- [x] Keycloak 26 realm (`infrastructure/keycloak/ecommerce-realm.json`) with `CUSTOMER`/`SELLER`/`SUPPORT`/`ADMIN` roles, clients (`ecommerce-web`, `ecommerce-gateway`, `ecommerce-service-client`, `ecommerce-dev-cli`), and local dev test users (`customer1`, `customer2`, `seller1`, `support1`, `admin1`)
- [x] Helper scripts (`infrastructure/scripts/get-dev-token.{ps1,sh}`, `migrate-all.{ps1,sh}`) and updated `.env.example`
- [x] `shared/common-security` module (Keycloak JWT role/scope converter for servlet & reactive, audience/issuer validation, RFC 9457 `401`/`403` handlers, `CurrentUser` / `SecurityContextHelper`, 10 unit tests) + ArchUnit security hygiene rules (11 `architecture-tests`)
- [x] `api-gateway` Phase 2 production baseline (explicit external routes blocking `/internal/**`, public vs authenticated routes, explicit CORS, Redis rate limiting + test fallback, request size limit `413`, header sanitization, Resilience4j `503` fallback, 16 WebFlux security/routing tests)
- [x] All 13 backend services upgraded with `common-security`, OAuth2 Resource Server JWT validation (`issuer-uri` + `jwk-set-uri`), `@EnableMethodSecurity`, role/ownership baseline endpoints, aligned `local`/`test` profiles, and `common-security-test` MockMvc security tests (56 service tests total across 14 services)
- [x] Full reactor `.\mvnw.cmd spotless:check test` verified across 21 reactor projects (96 tests passing, 0 failures/errors/skipped) and Phase 2 docs updated (`README.md`, `local-development.md`, `security-model.md`, `IMPLEMENTATION_CHECKLIST.md`)
- [x] Independent Phase 2 verification & live Compose/Keycloak/Gateway auth smoke test sign-off (`@verifier`)

---

## Phase 3 — Core Commerce

- [ ] `customer-service`: Profile creation/lookup by Keycloak `sub`, address book CRUD, ownership enforcement
- [ ] `catalog-service`: Categories, products, SKUs, MinIO media pre-signed URLs, outbox (`ProductCreated`, `ProductUpdated`)
- [ ] `search-service`: Kafka consumers updating Elasticsearch `products` index, faceted search & autocomplete endpoints
- [ ] `inventory-service`: Atomic stock reservation/commit/release, idempotency, TTL expiration sweep, outbox (`InventoryReserved`, `InventoryReservationFailed`, `InventoryReleased`)
- [ ] `cart-service`: Redis cart operations, guest-to-user merge, catalog/pricing/inventory/promo integration
- [ ] `pricing-service`: Base prices, price rules, `BigDecimal` tax/quote endpoint

---

## Phase 4 — Checkout & Payments

- [ ] `order-service`: Checkout Saga orchestrator (`POST /api/v1/orders` with `Idempotency-Key`), immutable order snapshots, compensation & stuck-saga recovery, outbox (`OrderPlaced`, `OrderConfirmed`, `OrderCancelled`)
- [ ] `payment-service`: Payment intents, mock/gateway adapter, idempotency, HMAC webhook verification, refunds, outbox (`PaymentAuthorized`, `PaymentFailed`, `PaymentRefunded`)
- [ ] End-to-end checkout happy path and compensation flow verified with outbox relay and Kafka consumers

---

## Phase 5 — Extended Features

- [ ] `promotion-service`: Campaign & coupon validation, usage limit enforcement, discount calculation
- [ ] `shipping-service`: `OrderConfirmed` consumer, carrier integration, tracking updates, webhook verification, outbox (`ShipmentCreated`, `ShipmentDelivered`)
- [ ] `notification-service`: Idempotent Kafka consumers, template rendering, email/SMS provider adapter, delivery audit
- [ ] `review-service`: Verified-purchase eligibility projection, review CRUD, moderation workflow
- [ ] `admin-service`: Backoffice endpoints (`ADMIN`/`SUPPORT`), operational audit log, refund/cancel orchestration
- [ ] `integration-tests/end-to-end-tests`: Testcontainers full platform E2E suite

---

## Phase 6 — Production Readiness

- [ ] Grafana dashboards (Gateway/Checkout Golden Signals, Outbox Lag, Kafka DLQ, JVM/HikariCP) and OpenTelemetry end-to-end trace verification
- [ ] Resilience, chaos/fault-injection (DLQ replay, outbox recovery), and load testing (flash-sale inventory contention, checkout throughput, search p95 latency)
- [ ] Kubernetes / Helm charts per service with HPA, PodDisruptionBudgets, NetworkPolicies, and K8s probes
- [ ] Security audit, secret rotation runbooks, and backup/restore drills
