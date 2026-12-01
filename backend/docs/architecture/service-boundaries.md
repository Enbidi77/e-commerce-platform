# Service Boundaries & Bounded Contexts

This document defines the 14 deployable backend services in the E-Commerce Microservices Platform, why each service exists, what each owns, how services depend on one another, and the architectural trade-offs relative to a modular monolith.

> **Identity Note**: Authentication and identity management are provided by **Keycloak** (OAuth2 / OIDC) at the infrastructure layer, paired with `customer-service` for business-level customer profiles/addresses and `shared/common-security-test` for test helpers. There is intentionally no empty `identity-integration` pass-through service.

---

## 1. Service Responsibility Matrix

| Service | Bounded Context | Core Responsibilities | Primary Consumers |
| --- | --- | --- | --- |
| `api-gateway` | Edge / Ingress | Single external entry point, JWT validation (OAuth2 Resource Server), route-level rate limiting, correlation ID propagation (`X-Correlation-Id`), request routing | Web/Mobile clients via BFF or direct REST |
| `customer-service` | Customer & Account | Customer profiles linked to Keycloak `sub`, shipping/billing address book, preferences, seller onboarding metadata | `api-gateway`, `order-service`, `shipping-service` |
| `catalog-service` | Product Catalog | Products, variants/SKUs, categories, attributes, brand metadata, media asset references (MinIO object keys) | `api-gateway`, `search-service`, `cart-service`, `order-service` |
| `inventory-service` | Stock & Reservations | Warehouse/SKU available & reserved stock counts, optimistic/pessimistic concurrency control, time-bounded reservations (TTL), release & deduction | `order-service` (Saga), `cart-service` (soft check), `catalog-service` (events) |
| `cart-service` | Shopping Cart | Ephemeral and authenticated user carts, item add/update/remove, guest-to-user cart merge, TTL expiration | `api-gateway`, `order-service` (checkout read/clear) |
| `pricing-service` | Pricing & Tax | Base price schedules, currency precision (`BigDecimal`), price rules, tax calculation hooks, checkout price snapshotting | `catalog-service`, `cart-service`, `order-service` |
| `promotion-service` | Promotions & Coupons | Promo codes, campaign eligibility rules, usage limits/redemption tracking, discount calculation | `cart-service`, `order-service` |
| `order-service` | Order & Checkout Saga | Order lifecycle state machine, checkout Saga orchestration, immutable order line/price/address snapshots, idempotency keys, transactional outbox | `api-gateway`, `payment-service`, `inventory-service`, `shipping-service` |
| `payment-service` | Payments & Refunds | Payment intents, gateway authorization/capture/refunds, webhook signature verification, ledger entries, idempotent payment operations | `order-service`, external payment gateway webhooks (via `api-gateway`) |
| `shipping-service` | Fulfillment & Delivery | Shipment creation, carrier rate/label integration, tracking events, delivery confirmation | `order-service`, carrier webhooks (via `api-gateway`) |
| `notification-service` | Customer Communications | Email/SMS/push notifications triggered by domain events (`OrderPlaced`, `PaymentFailed`, `ShipmentCreated`, `ShipmentDelivered`), template rendering, delivery audit | Async consumer of domain events only |
| `review-service` | Ratings & Reviews | Product ratings, verified-purchase review validation, moderation status, aggregated rating summaries | `api-gateway`, `catalog-service` / `search-service` (async) |
| `search-service` | Product Search & Discovery | Denormalized read-optimized search index (Elasticsearch), faceted filtering, full-text relevance, autocomplete; rebuilt via catalog/inventory/review events | `api-gateway` |
| `admin-service` | Backoffice Operations | Internal operational views, catalog/order/refund overrides, seller & moderation workflows, audit trail queries | Internal admin UI via `api-gateway` (`ADMIN` / `SUPPORT` roles) |

---

## 2. Service Dependency Matrix

### Synchronous Dependencies (REST / HTTP Service Clients + Resilience4j)

Synchronous calls are strictly limited to **query/validation/command steps that require immediate user-facing consistency** during a request or an orchestrated Saga step. Cross-service calls **never** bypass API boundaries to read another service's database.

| Caller | Target Service | Purpose | Resilience Strategy |
| --- | --- | --- | --- |
| `api-gateway` | All public-facing services | Edge routing & JWT forwarding | Circuit breaker, timeout, rate limiter |
| `cart-service` | `catalog-service`, `pricing-service`, `promotion-service`, `inventory-service` | Validate SKU availability, compute unit prices & promo discounts | Short timeout, circuit breaker, degraded fallback (e.g., omit promo preview on failure) |
| `order-service` | `customer-service` | Resolve & snapshot verified shipping address | Timeout + circuit breaker + retry (GET only) |
| `order-service` | `cart-service` | Fetch active cart snapshot at checkout initiation | Timeout + circuit breaker |
| `order-service` | `pricing-service`, `promotion-service` | Authoritative server-side price & discount calculation at checkout | Timeout + circuit breaker (fail-closed at checkout) |
| `order-service` | `inventory-service` | Reserve stock during checkout Saga (or via Saga command/sync step) | Idempotency key + timeout + retry on transient 5xx + compensation on failure |
| `order-service` | `payment-service` | Authorize payment during checkout Saga | Idempotency key + timeout + circuit breaker + compensation (refund/void) |
| `admin-service` | `order-service`, `catalog-service`, `payment-service`, `review-service` | Operational actions & admin queries (with `ADMIN`/`SUPPORT` JWT forwarding) | Timeout + circuit breaker |

### Asynchronous Dependencies (Kafka Events via Transactional Outbox)

| Producer | Events Published | Downstream Consumers |
| --- | --- | --- |
| `catalog-service` | `ProductCreated`, `ProductUpdated` | `search-service`, `inventory-service`, `pricing-service`, `cart-service` |
| `inventory-service` | `InventoryReserved`, `InventoryReservationFailed`, `InventoryReleased` | `order-service`, `search-service` (stock badge projection) |
| `order-service` | `OrderPlaced`, `OrderConfirmed`, `OrderCancelled` | `notification-service`, `cart-service` (clear cart), `inventory-service` (release/commit), `shipping-service` (create shipment on `OrderConfirmed`), `review-service` (verified purchase eligibility) |
| `payment-service` | `PaymentAuthorized`, `PaymentFailed`, `PaymentRefunded` | `order-service`, `notification-service` |
| `shipping-service` | `ShipmentCreated`, `ShipmentDelivered` | `order-service`, `notification-service` |

---

## 3. Why Each Service Exists & Trade-Offs vs. Modular Monolith

Microservices introduce operational complexity (distributed tracing, eventual consistency, independent deployments, schema isolation). Every service in this platform is justified by a distinct scaling profile, consistency boundary, or failure-isolation requirement—while explicitly acknowledging where a modular monolith would be simpler.

### Clearly Justified Independent Services
- **`inventory-service`**: Experiences extreme write contention during flash sales and requires specialized concurrency control (optimistic locking / atomic conditional updates + TTL reservation sweeps) isolated from catalog reads.
- **`payment-service`**: Subject to PCI-DSS scope minimization, external payment gateway latency, strict idempotency, and audit ledger isolation.
- **`search-service`**: CQRS read projection backed by Elasticsearch with fundamentally different query patterns, indexing pipelines, and scaling characteristics than transactional PostgreSQL services.
- **`notification-service`**: Purely asynchronous I/O-bound consumer of domain events; external SMTP/SMS provider outages must never degrade checkout latency.
- **`cart-service`**: High read/write throughput for anonymous and authenticated shoppers, ideally served by Redis with short-lived state rather than heavy transactional tables.
- **`order-service`**: Owns the Checkout Saga state machine and financial/legal order snapshots; isolating it prevents catalog or notification spikes from disrupting order integrity.
- **`shipping-service`**: Integrates with slow/flaky third-party carrier APIs and webhooks.

### Services with Modular-Monolith Trade-Offs (Explicitly Evaluated)
- **`pricing-service` vs. `catalog-service` / `promotion-service`**:
  - *Why separate*: Dynamic pricing rules, regional tax hooks, and high-frequency price updates evolve on a different cadence than product descriptive metadata (`catalog-service`) or marketing campaigns (`promotion-service`).
  - *Trade-off*: Cart and checkout require coordinated calls across Catalog, Pricing, and Promotion. If team size is small (< 8 engineers), `pricing-service` and `promotion-service` are strong candidates to consolidate into a single `commercial-pricing` module/service to reduce network hops at checkout.
- **`admin-service`**:
  - *Why separate*: Separates backoffice BFF/aggregation, bulk moderation, and operational audit endpoints from public customer traffic, enabling stricter network policies and RBAC (`ADMIN`, `SUPPORT`).
  - *Trade-off*: Must never replicate business rules owned by `order-service` or `payment-service`—it orchestrates via those services' internal/admin APIs rather than touching their databases.
- **`review-service`**:
  - *Why separate*: User-generated content has high read volume, spam/moderation workflows, and can fail open (product pages still render if reviews time out).
  - *Trade-off*: Requires listening to `OrderConfirmed`/`ShipmentDelivered` events to verify genuine purchases.

---

## 4. Boundary Enforcement Rules

1. **No Shared Domain/JPA Libraries**: Shared modules (`common-observability`, `common-messaging`, `common-security-test`) contain only cross-cutting contracts and telemetry helpers—never JPA entities or business logic.
2. **No Cross-Service Code Imports**: Enforced automatically by ArchUnit in `backend/integration-tests/architecture-tests`.
3. **No Cross-Service Database Access**: Each service connects only to its own database/schema or datastore.
4. **Snapshots at Boundaries**: `order-service` persists immutable snapshots of customer address, SKU title, unit price, tax, and promo discount at checkout so historical orders never break if catalog or pricing data later changes.
