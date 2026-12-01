# ADR-003: Kafka Transactional Outbox & Orchestrated Checkout Saga

- **Status**: Accepted
- **Date**: 2026-12-01
- **Context**: Coordinating distributed state transitions across `order-service`, `inventory-service`, `payment-service`, `cart-service`, `shipping-service`, and `notification-service` without distributed 2PC locks.

## Decision

1. **Orchestrated Saga in `order-service` for Checkout**:
   - `order-service` acts as the explicit Saga orchestrator for the synchronous checkout critical path: validate cart/prices -> persist `Order(PENDING)` -> reserve stock in `inventory-service` -> authorize payment in `payment-service` -> confirm order (`CONFIRMED`) or execute deterministic compensation (`release` inventory, `CANCELLED`).
   - Subsequent post-confirmation workflows (`shipping-service` shipment creation, `cart-service` clearing, `notification-service` emails/SMS) execute asynchronously via Kafka domain events.
2. **Transactional Outbox Pattern**:
   - Services publishing authoritative events (`order-service`, `payment-service`, `inventory-service`, `catalog-service`, `shipping-service`) write `DomainEventEnvelope<T>` payloads into a local PostgreSQL `outbox_events` table within the **same ACID transaction** as the domain aggregate update.
   - An outbox relay publishes pending records to Kafka partitioned by `aggregateId`.
3. **At-Least-Once Delivery + Idempotent Consumers**:
   - Every Kafka consumer deduplicates by `eventId` in a local `processed_events` table (or performs idempotent upsert/state checks) and routes unrecoverable failures to `<topic>.dlq` (`EventTopics.dlqOf(topic)`).
   - Synchronous mutating Saga endpoints require `Idempotency-Key` (typically `orderId` for internal Saga commands).

## Alternatives Considered

- **Pure Choreography for Checkout**: Rejected for the checkout critical path because multi-step compensations (e.g., payment failure after inventory reservation) become scattered across multiple services and harder to audit, timeout, or recover.
- **Direct Kafka Publish After DB Commit (Dual-Write)**: Rejected because a process crash or broker blip between DB commit and `kafkaTemplate.send()` silently drops events and leaves systems inconsistent.
- **XA / Two-Phase Commit (2PC)**: Rejected due to poor availability, lock holding across external payment gateways, and lack of heterogeneous support across PostgreSQL, Redis, and Kafka.

## Consequences

### Positive
- Zero dual-write data loss between database commits and Kafka event emission.
- Single, inspectable checkout state machine and explicit compensation order in `order-service`.
- Natural recovery path via stuck-saga reconciliation and `.dlq` replay.

### Negative / Trade-offs
- Slight publication latency (milliseconds to low seconds) between DB commit and Kafka delivery via outbox relay.
- Requires every consumer to implement idempotent event handling and `outbox_events` / `processed_events` tables.
