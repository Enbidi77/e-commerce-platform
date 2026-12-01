# Data Ownership & Storage Strategy

Each service in the E-Commerce Microservices Platform has **exclusive ownership** of its persistent state. No service may query, join against, or mutate another service's database tables, schemas, or cache namespaces.

---

## 1. Database & Datastore Ownership Matrix

| Service | Primary Datastore | Isolation Mechanism | Secondary / Ephemeral Store | Notes |
| --- | --- | --- | --- | --- |
| `api-gateway` | None (stateless) | N/A | Redis (optional rate-limiting buckets) | No business persistence |
| `customer-service` | PostgreSQL | Dedicated DB / schema (`customer_db`) | Redis (optional profile read cache) | Stores profile & addresses keyed by Keycloak `sub` |
| `catalog-service` | PostgreSQL | Dedicated DB / schema (`catalog_db`) | MinIO (product images/media), Redis (hot catalog read cache) | System of record for products, SKUs, categories; emits events to `search-service` |
| `inventory-service` | PostgreSQL | Dedicated DB / schema (`inventory_db`) | Redis (optional read-through stock badge) | System of record for stock quantities and `inventory_reservations` |
| `cart-service` | Redis (primary) | Key prefix `cart:{tenant/userId}` | PostgreSQL (optional persistent abandoned-cart archive in later phases) | Optimized for low-latency mutations and automatic TTL expiry |
| `pricing-service` | PostgreSQL | Dedicated DB / schema (`pricing_db`) | Redis (short-TTL price lookup cache) | All monetary values stored as `NUMERIC(19,4)` / `BigDecimal` |
| `promotion-service` | PostgreSQL | Dedicated DB / schema (`promotion_db`) | None | Owns campaigns, coupon codes, and redemption counts |
| `order-service` | PostgreSQL | Dedicated DB / schema (`order_db`) | None | Owns orders, immutable order lines, saga state, `outbox_events`, `idempotency_keys` |
| `payment-service` | PostgreSQL | Dedicated DB / schema (`payment_db`) | None | Owns payment intents, transactions, refunds, `outbox_events`, `idempotency_keys` |
| `shipping-service` | PostgreSQL | Dedicated DB / schema (`shipping_db`) | None | Owns shipments, carrier tracking state, `outbox_events` |
| `notification-service` | PostgreSQL | Dedicated DB / schema (`notification_db`) | None | Owns notification logs, templates, and `processed_events` (deduplication) |
| `review-service` | PostgreSQL | Dedicated DB / schema (`review_db`) | None | Owns reviews, moderation state, and `verified_purchase_projections` |
| `search-service` | Elasticsearch | Dedicated indices (`products_v1`, alias `products`) | None | **Read-only CQRS projection** built from Kafka events (`ProductCreated`, `ProductUpdated`, inventory/review updates); no PostgreSQL required |
| `admin-service` | PostgreSQL | Dedicated DB / schema (`admin_db`) | None | Stores only backoffice audit logs & admin operational metadata; delegates domain mutations to owning services |

---

## 2. Core Data Isolation Rules

### 2.1 Zero Cross-Service Joins or Foreign Keys
- Foreign key constraints exist **only within a single service's schema**.
- Cross-service references use opaque **logical identifiers** (e.g., `customerId`, `skuId`, `orderId`, `paymentId` as UUIDs/strings), never SQL `FOREIGN KEY` constraints across schemas.
- Views or queries spanning two services' schemas are strictly prohibited.

### 2.2 Snapshot Semantics Over Live References
- When `order-service` creates an order, it records a point-in-time snapshot of:
  - Product name, SKU code, and selected attributes
  - Unit price, tax amount, discount amount, currency (`ISO 4217`)
  - Shipping and billing address fields
- This prevents historical financial records from mutating when a seller edits a product title or price in `catalog-service` or `pricing-service`.

### 2.3 Monetary Precision Rule
- **PostgreSQL**: Use `NUMERIC(19, 4)` (or `DECIMAL(19, 4)`) for prices, discounts, taxes, and totals, paired with an explicit `VARCHAR(3)` `currency` column (e.g., `USD`, `EUR`, `VND`).
- **Java**: Always use `java.math.BigDecimal` (and `Currency` / ISO code). `float`, `double`, `Float`, and `Double` are banned in monetary domain/API packages and enforced by ArchUnit tests.

### 2.4 Redis Usage Rules
- **Cart state (`cart-service`)**: Primary store with explicit TTLs (e.g., 7 days for guest carts, 30 days for authenticated carts) and optimistic versioning or atomic Lua/hash updates where needed.
- **Caching (`catalog-service`, `pricing-service`)**: Treated strictly as a disposable read cache with explicit TTLs and cache-aside invalidation. Never store authoritative financial or inventory reservation state solely in Redis.
- **Rate limiting (`api-gateway`)**: Ephemeral token-bucket counters.

### 2.5 Elasticsearch Search Projection Rules
- `search-service` is **never** the source of truth.
- Elasticsearch indices must be rebuildable from scratch via catalog re-indexing / Kafka replay or batch sync from `catalog-service`.
- Index mapping changes use versioned indices (`products_v1` -> `products_v2`) behind a stable read alias (`products`) for zero-downtime reindexing.

### 2.6 Object Storage (MinIO / S3-Compatible)
- Product images, review attachments, and invoice PDFs are stored in MinIO buckets owned by `catalog-service` / `review-service` / `order-service` respectively.
- Databases store only object keys/metadata and content hashes—never large binary blobs (`BYTEA`) in PostgreSQL.
- Clients upload/download via short-lived pre-signed URLs or gated media endpoints after MIME type and size validation.

### 2.7 Schema Migrations
- Every PostgreSQL-backed service manages its own schema independently using **Flyway** (`src/main/resources/db/migration/V{N}__{description}.sql`).
- Migrations follow expand-and-contract (backward-compatible) rules so rolling deployments never break running N-1 instances.
