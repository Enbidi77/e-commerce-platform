# Communication Patterns & Checkout Saga

This document defines how services communicate synchronously and asynchronously, how failures are isolated, and how distributed checkout transactions are coordinated.

---

## 1. Synchronous vs. Asynchronous Decision Framework

| Dimension | Synchronous (REST / HTTP Service Clients) | Asynchronous (Kafka + Transactional Outbox) |
| --- | --- | --- |
| **Use When** | Immediate response is required for the caller to proceed (reads, price/promo calculation, gateway routing, immediate reservation/auth command in orchestrated saga) | Downstream work is decoupled, eventual consistency is acceptable, or multiple subscribers react to a state change |
| **Transport** | HTTP/1.1 or HTTP/2 JSON over internal service network using Spring HTTP Interface Clients (`@HttpExchange`) / `RestClient` | Apache Kafka topics with `DomainEventEnvelope<T>` JSON payloads |
| **Resilience** | Resilience4j TimeLimiter, CircuitBreaker, Retry (idempotent GETs or idempotency-keyed POSTs only), Bulkhead | Transactional Outbox table + At-least-once delivery + Idempotent consumers + Dead Letter Queues (`<topic>.dlq`) |
| **Coupling** | Temporal coupling (target must be reachable within timeout budget) | Temporal decoupling (producer succeeds locally even if consumer is temporarily down) |

### Hard Rules
1. **No synchronous fan-out storms**: Public read endpoints (like product search/listing) must read from a single service (`search-service`) rather than synchronously calling 4+ services per item.
2. **Every outbound HTTP call has an explicit timeout**: Never rely on infinite or multi-minute default socket timeouts.
3. **Never publish to Kafka inside an HTTP request thread directly after DB commit without an Outbox**: Dual-writes (`db.save()` followed by `kafkaTemplate.send()`) lose events on crash or network blips and are prohibited for critical state transitions.

---

## 2. Transactional Outbox Pattern

Services that emit authoritative domain events (`order-service`, `payment-service`, `inventory-service`, `catalog-service`, `shipping-service`) use the **Transactional Outbox**:

1. **Atomic Local Transaction**: Within a single PostgreSQL ACID transaction, the service updates its domain aggregate (e.g., `orders` row) **and** inserts a serialized `DomainEventEnvelope<T>` row into its local `outbox_events` table (`status = 'PENDING'`).
2. **Relay / Publisher**: An outbox poller (or CDC Debezium connector in higher-throughput phases) reads `PENDING` rows ordered by `created_at`, publishes to Kafka using `aggregateId` as the partition key (preserving per-aggregate ordering), and marks rows `PUBLISHED` (or `FAILED` / `DEAD_LETTERED` per `OutboxStatus` after retry exhaustion for alerting).
3. **Idempotent Consumers**: Because outbox relay guarantees **at-least-once** delivery, every Kafka consumer records processed `eventId` values in a local `processed_events` table (within the consumer's local transaction) or performs idempotent state transitions.

---

## 3. Checkout Saga Overview (Orchestrated by `order-service`)

Checkout spans `cart-service`, `pricing-service`, `promotion-service`, `inventory-service`, `payment-service`, `order-service`, and `notification-service`. We use **Saga Orchestration** centered in `order-service` rather than pure choreography so the multi-step checkout workflow, compensation order, and timeout handling live in one inspectable state machine.

### Happy Path
1. Client sends `POST /api/v1/orders` with `Idempotency-Key` header, `shippingAddressId`, `paymentMethodToken`, and optional `promoCode`.
2. `order-service` verifies idempotency key (returning cached response if already processed) and fetches authoritative cart items (`cart-service`), customer address (`customer-service`), prices (`pricing-service`), and discount (`promotion-service`).
3. `order-service` persists the `Order` in `PENDING` state with immutable snapshots and records `OrderPlaced` in `outbox_events`.
4. `order-service` calls `inventory-service` (`POST /internal/v1/reservations` with `orderId` as idempotency key) to reserve stock (TTL 15 min) -> `InventoryReserved`.
5. `order-service` transitions order to `INVENTORY_RESERVED`, then calls `payment-service` (`POST /internal/v1/payments/authorize` with `orderId` as idempotency key) -> `PaymentAuthorized`.
6. `order-service` transitions order to `CONFIRMED`, triggers inventory deduction/commit and cart clearing, and writes `OrderConfirmed` to `outbox_events`.
7. Downstream consumers react asynchronously: `shipping-service` creates a shipment (`ShipmentCreated`), `notification-service` sends order confirmation.

### Compensation Paths
- **Inventory reservation fails**: `order-service` marks order `CANCELLED` (reason: `OUT_OF_STOCK`), emits `OrderCancelled`. No payment was attempted.
- **Payment authorization fails or times out**: `order-service` compensates by calling `inventory-service` to release the reservation (`InventoryReleased`), marks order `CANCELLED` (reason: `PAYMENT_FAILED`), and emits `OrderCancelled`.
- **Saga Timeout**: A scheduled recovery job in `order-service` checks orders stuck in `PENDING` or `INVENTORY_RESERVED` beyond the SLA window, queries downstream status idempotently, and either completes or compensates.

```mermaid
sequenceDiagram
    autonumber
    actor Customer
    participant GW as api-gateway
    participant Ord as order-service
    participant Cart as cart-service
    participant Price as pricing-service
    participant Inv as inventory-service
    participant Pay as payment-service
    participant Kafka as Kafka Outbox Bus
    participant Ship as shipping-service
    participant Notif as notification-service

    Customer->>GW: POST /api/v1/orders (Idempotency-Key)
    GW->>Ord: Forward request + JWT + X-Correlation-Id
    Ord->>Cart: GET active cart items
    Cart-->>Ord: Cart items
    Ord->>Price: POST calculate totals & taxes
    Price-->>Ord: Authoritative BigDecimal totals
    Ord->>Ord: Persist Order (PENDING) + Outbox(OrderPlaced)
    Ord->>Inv: POST /internal/v1/reservations (orderId)
    alt Inventory Available
        Inv-->>Ord: 201 Reserved (InventoryReserved)
        Ord->>Ord: Update Order -> INVENTORY_RESERVED
        Ord->>Pay: POST /internal/v1/payments/authorize (orderId)
        alt Payment Authorized
            Pay-->>Ord: 200 Authorized (PaymentAuthorized)
            Ord->>Ord: Update Order -> CONFIRMED + Outbox(OrderConfirmed)
            Ord-->>GW: 201 Created (CONFIRMED)
            GW-->>Customer: 201 Created
            Ord->>Kafka: Relay OrderConfirmed
            Kafka->>Ship: Consume OrderConfirmed -> Create Shipment
            Kafka->>Cart: Consume OrderConfirmed -> Clear Cart
            Kafka->>Notif: Consume OrderConfirmed -> Send Email
        else Payment Failed
            Pay-->>Ord: 402/5xx Payment Failed
            Ord->>Inv: POST /internal/v1/reservations/{id}/release
            Inv-->>Ord: 200 Released (InventoryReleased)
            Ord->>Ord: Update Order -> CANCELLED + Outbox(OrderCancelled)
            Ord-->>GW: 422 Problem Details (Payment Failed)
            GW-->>Customer: 422 Problem Details
        end
    else Insufficient Stock
        Inv-->>Ord: 409 Insufficient Stock
        Ord->>Ord: Update Order -> CANCELLED + Outbox(OrderCancelled)
        Ord-->>GW: 409 Problem Details (Out of Stock)
        GW-->>Customer: 409 Problem Details
    end
```
