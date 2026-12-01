# ADR-002: Service Boundaries & Database-per-Service Data Ownership

- **Status**: Accepted
- **Date**: 2026-12-01
- **Context**: Designing a production-grade Java E-Commerce platform with independent team scalability, fault isolation, and clean domain boundaries.

## Context & Problem

An e-commerce backend spans markedly different workloads: high-read/search-heavy product browsing, high-contention flash-sale inventory updates, ephemeral cart mutations, strict PCI-adjacent payment flows, orchestrated multi-step checkout, and asynchronous notifications. Sharing a single database schema or deploying a shared JPA entity library across services creates tight coupling, schema lock contention, and coordinated deployment bottlenecks.

Conversely, splitting every minor sub-feature into a separate microservice (such as an empty identity pass-through service) adds unnecessary network hops and operational overhead.

## Decision

1. **14 Bounded-Context Services**:
   - Edge: `api-gateway`
   - Core Commerce: `customer-service`, `catalog-service`, `inventory-service`, `cart-service`, `pricing-service`, `promotion-service`, `order-service`, `payment-service`, `shipping-service`
   - Supporting & Read Projections: `notification-service`, `review-service`, `search-service`, `admin-service`
   - **No `identity-integration` service**: Authentication/OIDC is handled directly by **Keycloak**, with customer business profiles in `customer-service` and shared test utilities in `shared/common-security-test`.
2. **Database-per-Service Isolation**:
   - Each stateful service owns its own logical PostgreSQL database (or dedicated engine: Redis for `cart-service`, Elasticsearch for `search-service`), managed exclusively by its own Flyway migrations (or index mappings).
   - Zero cross-service SQL joins, zero cross-service foreign keys, and **no shared JPA entity JAR**.
3. **Boundary Enforcement**:
   - Shared libraries (`common-observability`, `common-messaging`, `common-security-test`) contain only cross-cutting technical contracts.
   - `integration-tests/architecture-tests` (ArchUnit) enforces zero cross-service package imports.
4. **Immutable Order Snapshots**:
   - `order-service` snapshots product title, SKU, unit price, tax, discount, and shipping address at checkout time rather than holding live foreign references.

## Consequences

### Positive
- Independent schema evolution, scaling (e.g., scaling `search-service` or `inventory-service` independently), and failure isolation.
- Clear ownership per bounded context and protection against accidental distributed monolith coupling.

### Negative / Trade-offs
- No cross-service ACID SQL transactions; checkout requires an orchestrated Saga and `search-service` relies on eventual consistency via Kafka events.
- `pricing-service` and `promotion-service` add network hops during cart/checkout evaluation; if team capacity is small, they remain documented candidates for consolidation into a single pricing/promotions service without breaking external gateway contracts.
