# ADR-004: Inventory Concurrency Control & Reservation Expiration

- **Status**: Accepted
- **Date**: 2026-12-01
- **Context**: `inventory-service` must prevent overselling during concurrent checkouts and flash sales while avoiding indefinite stock lockouts when checkout fails or stalls.

## Decision

1. **Authoritative Database-Level Atomic Stock Guard**:
   - Stock balances (`available_quantity`, `reserved_quantity`) are owned exclusively by `inventory-service` in PostgreSQL.
   - Reservations execute inside a local ACID transaction using either **atomic conditional SQL updates** (`UPDATE inventory_items SET available_quantity = available_quantity - :qty, reserved_quantity = reserved_quantity + :qty WHERE sku_id = :skuId AND available_quantity >= :qty`) or **optimistic locking (`@Version`) with bounded retry** on contention, falling back to `SELECT ... FOR UPDATE` ordered deterministically by `sku_id` when reserving multi-SKU baskets to prevent deadlocks.
2. **Idempotent Reservation Records**:
   - `inventory_reservations` enforces a unique constraint on `(order_id, sku_id)` (or `reservation_key` = `orderId`), making duplicate Saga retry calls idempotent.
3. **Time-Bounded Reservations (TTL Sweep)**:
   - Every `RESERVED` record stores an `expires_at` timestamp (default 15 minutes).
   - A scheduled sweep job reclaims expired `RESERVED` records (`status -> EXPIRED`), atomically restores `available_quantity`, and writes `InventoryReleased` to the `outbox_events` table.
4. **No Redis-Only Authoritative Stock**:
   - Redis may cache read-only stock badges for product browsing, but authoritative stock deduction and reservation checks always execute against PostgreSQL.

## Alternatives Considered

- **Redis Distributed Locks / Lua Scripts as Source of Truth**: Rejected as primary truth because Redis persistence/failover edge cases risk overselling or diverging from relational `inventory_reservations` audit records.
- **Unbounded Pessimistic Locking Without SKU Ordering**: Rejected due to deadlock risk on multi-item carts and reduced throughput.

## Consequences

### Positive
- Strong protection against overselling (`available_quantity >= 0` enforced at DB level).
- Deadlock-safe multi-SKU reservations via deterministic `sku_id` ordering.
- Automatic self-healing of abandoned/crashed checkouts via TTL expiration sweep.

### Negative / Trade-offs
- High-contention hot SKUs require careful index design, short transactions, and deadlock/optimistic-retry tuning under load testing.
