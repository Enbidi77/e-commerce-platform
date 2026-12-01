# Reliability, Fault Tolerance & Recovery Runbook

This document describes how the platform handles partial failures, retries, timeouts, dead-letter events, and operational recovery without losing orders, double-charging customers, or leaking inventory.

---

## 1. Resilience4j Policies (Synchronous Calls)

Every outbound HTTP client (`RestClient` / `@HttpExchange`) is protected by Resilience4j:

| Policy | Purpose | Recommended Guidelines |
| --- | --- | --- |
| **TimeLimiter / HTTP Timeout** | Prevent thread exhaustion on slow dependencies | Connect timeout `1–2s`; read timeout `2–5s` for standard queries, `8–10s` for external payment authorization |
| **CircuitBreaker** | Fail fast when a downstream service has sustained errors/timeouts | Sliding window (count/time-based), open at >= 50% failure rate, short wait duration (`10–30s`) before `HALF_OPEN` probe |
| **Retry** | Recover from transient network blips / 502 / 503 | **Only** on idempotent `GET` requests or `POST` calls protected by an `Idempotency-Key`; max 2–3 attempts with exponential backoff + jitter |
| **Bulkhead** | Isolate thread/concurrency pools per downstream target | Prevents slow `shipping-service` carrier calls from starving `order-service` checkout threads |

---

## 2. Outbox & Kafka Failure Recovery

### 2.1 Producer Side (Outbox Relay)
- **Failure**: Kafka broker temporarily unreachable.
- **Behavior**: Business transaction in PostgreSQL still commits with `outbox_events.status = 'PENDING'`. The outbox relay retries with exponential backoff until Kafka acknowledges (`acks=all`).
- **Monitoring**: Alert when `outbox_oldest_pending_age_seconds > 60` or rows enter `FAILED` state.

### 2.2 Consumer Side (Retries & DLQ)
- **Transient failure** (DB connection hiccup, downstream timeout): Kafka consumer retries with bounded exponential backoff (e.g., 3–5 attempts).
- **Poison pill / permanent schema/data failure**: Message is routed to `<topic>.dlq` (`EventTopics.dlqOf(topic)`) with failure headers (`exception-message`, `original-topic`, `correlationId`).
- **Recovery procedure**:
  1. Inspect DLQ message and `correlationId` in Grafana Loki / Tempo.
  2. Fix consumer bug or bad upstream state.
  3. Replay message from `.dlq` back to main topic (safe because all consumers deduplicate via `eventId` in `InboxProcessedContract` / `processed_events`).

---

## 3. Checkout Saga Failure & Reconciliation

### 3.1 Inventory Leak Prevention (TTL Sweep)
If `order-service` crashes *after* reserving inventory (`INVENTORY_RESERVED`) and *before* confirming or releasing it:
1. `inventory-service` persists an `expires_at` timestamp (e.g., +15 minutes) on every `RESERVED` row.
2. A scheduled sweep job in `inventory-service` transitions expired `RESERVED` rows to `EXPIRED`, atomically restores `available_quantity`, and emits `InventoryReleased` via its transactional outbox.

### 3.2 Stuck Saga Recovery (`order-service`)
A scheduled reconciliation job in `order-service` scans orders stuck in `PENDING` or `INVENTORY_RESERVED` older than the checkout timeout threshold:
- Queries `payment-service` by `orderId` (`GET /internal/v1/payments/by-order/{orderId}`):
  - If payment was actually `AUTHORIZED` (e.g., response timed out on client side), `order-service` advances to `CONFIRMED` (or initiates refund if inventory already expired).
  - If no payment or payment `FAILED`, `order-service` releases inventory reservation idempotently and transitions the order to `CANCELLED`.

---

## 4. Search Index Rebuild (`search-service`)

If Elasticsearch suffers data loss or requires a mapping change:
1. Create a new versioned index (`products_v2`) with updated mappings.
2. Trigger full catalog backfill from `catalog-service` (paginated snapshot endpoint or Kafka topic replay from earliest offset into a fresh consumer group).
3. Atomically swap the `products` alias from `products_v1` to `products_v2`.
4. Delete `products_v1` once verified.

---

## 5. Graceful Degradation Matrix

| Unavailable Dependency | Impacted User Flow | Expected Degraded Behavior |
| --- | --- | --- |
| `review-service` | Product detail page | Render product without reviews/rating badge; fail open |
| `notification-service` | Checkout completion | Order succeeds normally; notifications queued in Kafka and delivered on recovery |
| `search-service` | Search bar | Return `503` Problem Details on `/search`; direct category/product lookup via `catalog-service` remains available |
| `promotion-service` | Cart view | Cart still renders items and base prices with warning that promo preview is temporarily unavailable; checkout fails closed if user explicitly entered a promo code |
| `payment-service` | Checkout | Checkout fails cleanly with `503` Problem Details; inventory reservation is released automatically |
