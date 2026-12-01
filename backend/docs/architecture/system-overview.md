# System Overview

The **E-Commerce Microservices Platform** is a cloud-native, event-driven Java backend designed around Domain-Driven Design (DDD) bounded contexts, strict database-per-service isolation, and resilient synchronous/asynchronous communication.

---

## 1. High-Level Architecture Principles

1. **Bounded Contexts with Independent Persistence**: 14 deployable services (`api-gateway` + 13 domain/operational services) own their own schemas/datastores with zero cross-service SQL joins.
2. **Defense-in-Depth Security**: Keycloak issues OAuth2/OIDC JWTs; both `api-gateway` and every downstream microservice validate tokens and enforce RBAC + resource ownership.
3. **Resilient Sync + Reliable Async**: Synchronous HTTP Service Clients use Resilience4j timeouts/circuit breakers; asynchronous state propagation uses Kafka with the **Transactional Outbox** pattern and idempotent consumers.
4. **Monetary Precision**: All monetary amounts use `BigDecimal` + ISO-4217 currency codes (enforced by ArchUnit).
5. **Observability First**: Unified correlation IDs, OpenTelemetry tracing, Prometheus metrics, and structured JSON logs across all services.

---

## 2. C4 Level 1 — System Context Diagram

```mermaid
flowchart LR
    Customer["Customer (Web / Mobile Storefront)"]
    Seller["Seller (Merchant Portal)"]
    Admin["Admin / Support Staff (Backoffice UI)"]

    Platform["E-Commerce Backend Platform"]

    Keycloak["Keycloak (OAuth2 / OIDC Identity Provider)"]
    PaymentGW["External Payment Gateway (Stripe / Adyen)"]
    Carrier["External Shipping Carriers (UPS / FedEx / DHL)"]
    NotifProv["Email / SMS Providers (SMTP / Twilio)"]

    Customer -->|"Browse, Cart, Checkout, Orders (HTTPS)"| Platform
    Seller -->|"Manage Catalog & Fulfillment (HTTPS)"| Platform
    Admin -->|"Operations, Moderation, Refunds (HTTPS)"| Platform

    Platform -->|"Verify JWTs & Client Credentials (OIDC / JWKS)"| Keycloak
    Customer -->|"Login / Register (OIDC)"| Keycloak
    Platform -->|"Authorize / Capture / Refund (HTTPS)"| PaymentGW
    PaymentGW -->|"Payment Webhooks (Signed HTTPS)"| Platform
    Platform -->|"Create Labels & Track (HTTPS)"| Carrier
    Carrier -->|"Delivery Webhooks (Signed HTTPS)"| Platform
    Platform -->|"Send Transactional Emails / SMS"| NotifProv
```

---

## 3. C4 Level 2 — Container Diagram

```mermaid
flowchart TB
    Client["Storefront / Merchant / Admin Clients"]

    subgraph Edge["Edge & Identity"]
        GW["api-gateway (Spring Cloud Gateway)"]
        KC["Keycloak (OAuth2 / OIDC)"]
    end

    subgraph Core["Core Commerce Services"]
        Cust["customer-service"]
        Cat["catalog-service"]
        Inv["inventory-service"]
        Cart["cart-service"]
        Price["pricing-service"]
        Promo["promotion-service"]
        Ord["order-service (Checkout Saga)"]
        Pay["payment-service"]
        Ship["shipping-service"]
    end

    subgraph Supporting["Supporting & Read Services"]
        Search["search-service"]
        Rev["review-service"]
        Notif["notification-service"]
        Admin["admin-service"]
    end

    subgraph Infra["Data & Messaging Infrastructure"]
        PG[("PostgreSQL (Per-Service DBs)")]
        Redis[("Redis (Cart & Hot Cache)")]
        ES[("Elasticsearch (Search Index)")]
        MinIO[("MinIO (Product & Media Objects)")]
        Kafka[["Apache Kafka (Domain Events & DLQ)"]]
    end

    Client -->|"HTTPS + Bearer JWT"| GW
    GW -->|"OIDC / JWKS"| KC

    GW --> Cust
    GW --> Cat
    GW --> Cart
    GW --> Ord
    GW --> Search
    GW --> Rev
    GW --> Admin

    Ord -->|"Sync REST"| Cust
    Ord -->|"Sync REST"| Cart
    Ord -->|"Sync REST"| Price
    Ord -->|"Sync REST"| Promo
    Ord -->|"Sync REST (Reserve)"| Inv
    Ord -->|"Sync REST (Authorize)"| Pay

    Cart -->|"Sync REST"| Cat
    Cart -->|"Sync REST"| Price
    Cart -->|"Sync REST"| Promo
    Cart -->|"Sync REST"| Inv

    Admin -->|"Internal/Admin REST"| Ord
    Admin -->|"Internal/Admin REST"| Cat
    Admin -->|"Internal/Admin REST"| Pay
    Admin -->|"Internal/Admin REST"| Rev

    Cust --> PG
    Cat --> PG
    Cat --> MinIO
    Inv --> PG
    Price --> PG
    Promo --> PG
    Ord --> PG
    Pay --> PG
    Ship --> PG
    Rev --> PG
    Notif --> PG
    Admin --> PG

    Cart --> Redis
    Search --> ES

    Cat -->|"Outbox Events"| Kafka
    Inv -->|"Outbox Events"| Kafka
    Ord -->|"Outbox Events"| Kafka
    Pay -->|"Outbox Events"| Kafka
    Ship -->|"Outbox Events"| Kafka

    Kafka -->|"Consume"| Search
    Kafka -->|"Consume"| Notif
    Kafka -->|"Consume"| Ship
    Kafka -->|"Consume"| Cart
    Kafka -->|"Consume"| Rev
    Kafka -->|"Consume"| Inv
```

---

## 4. Shared Platform Modules & Verification Suites

| Module Path | Role |
| --- | --- |
| `backend/shared/common-observability` | Correlation ID filter/MDC, structured JSON Logback baseline, Micrometer/OpenTelemetry helpers, RFC 9457 Problem Details error helpers |
| `backend/shared/common-messaging` | `DomainEventEnvelope<T>`, outbox status & publisher contracts (no domain entities) |
| `backend/shared/common-security-test` | Reusable OAuth2/JWT mock test helpers for `CUSTOMER`, `SELLER`, `SUPPORT`, and `ADMIN` roles |
| `backend/integration-tests/architecture-tests` | ArchUnit suite enforcing no cross-service imports, feature-sliced package boundaries, constructor injection, and `BigDecimal`-only monetary types |
| `backend/integration-tests/end-to-end-tests` | Cross-service end-to-end / Testcontainers verification harness |

---

## 5. Related Documentation

- [Service Boundaries](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/service-boundaries.md)
- [Communication Patterns & Checkout Saga](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/communication-patterns.md)
- [Event Catalog](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/event-catalog.md)
- [Data Ownership & Storage Strategy](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/data-ownership.md)
- [Security Model](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/security-model.md)
- [Deployment Architecture](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/deployment-architecture.md)
- [Observability & Proposed SLOs](file:///d:/data/Doc/.content/e-com/backend/docs/architecture/observability-and-slos.md)
- [Checkout Saga & State Machines](file:///d:/data/Doc/.content/e-com/backend/docs/diagrams/checkout-saga.md)
