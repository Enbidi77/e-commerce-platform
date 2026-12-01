# Event Catalog

All asynchronous domain events published over Kafka use the canonical `DomainEventEnvelope<T>` contract defined in `shared/common-messaging`.

---

## 1. Canonical Event Envelope Schema

Every Kafka message value serializes `DomainEventEnvelope<T>` as JSON:

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `eventId` | `UUID` | Yes | Globally unique ID for this event instance (used for consumer deduplication) |
| `eventType` | `String` | Yes | Logical event name in PascalCase (e.g., `OrderPlaced`, `PaymentAuthorized`) |
| `eventVersion` | `int` | Yes | Positive integer schema version starting at `1` |
| `occurredAt` | `Instant` | Yes | UTC timestamp when the domain transition occurred (ISO-8601) |
| `producer` | `String` | Yes | Originating service name (e.g., `order-service`) |
| `correlationId` | `String` | Yes | End-to-end trace/correlation ID propagated from ingress |
| `causationId` | `String` | Optional | `eventId` or command ID that directly caused this event |
| `aggregateId` | `String` | Yes | Aggregate root ID; also used as the **Kafka message key** to guarantee partition ordering per aggregate |
| `payload` | `T` | Yes | Versioned domain event payload object |

### Example JSON Envelope

```json
{
  "eventId": "7f3c1e12-8b9a-4d3e-9a4e-1b2c3d4e5f6a",
  "eventType": "OrderPlaced",
  "eventVersion": 1,
  "occurredAt": "2026-12-01T08:30:00Z",
  "producer": "order-service",
  "correlationId": "corr-9a8b7c6d",
  "causationId": "req-12345",
  "aggregateId": "ord-01928374",
  "payload": {
    "orderId": "ord-01928374",
    "customerId": "cust-5511",
    "currency": "USD",
    "totalAmount": "149.9800",
    "items": [
      {
        "skuId": "sku-9001",
        "quantity": 2,
        "unitPrice": "74.9900"
      }
    ]
  }
}
```

> **Monetary Serialization Rule**: Monetary values in event payloads are encoded as JSON strings or exact JSON decimals derived from `BigDecimal` (never binary floats) along with an explicit ISO-4217 `currency` field.

---

## 2. Topic Naming & Partitioning Convention

- **Topic naming**: Defined in `com.ecommerce.common.messaging.EventTopics` (`ecommerce.catalog.events`, `ecommerce.inventory.events`, `ecommerce.order.events`, `ecommerce.payment.events`, `ecommerce.shipping.events`, `ecommerce.customer.events`, `ecommerce.promotion.events`, `ecommerce.review.events`, `ecommerce.notification.events`).
- **Dead Letter Queue (DLQ)**: Derived via `EventTopics.dlqOf(topic)` (`<topic>.dlq`) after bounded retry backoff.
- **Partition key**: `aggregateId` so all lifecycle events for a single Product, Order, Payment, or Shipment arrive in order within a partition.

---

## 3. Domain Events Catalog (v1)

### 3.1 Catalog Events (`catalog-service`, topic `ecommerce.catalog.events`)

| Event Type | Version | Trigger | Key Payload Fields | Primary Consumers |
| --- | --- | --- | --- | --- |
| `ProductCreated` | `1` | New product & initial SKUs created | `productId`, `sellerId`, `name`, `slug`, `categoryId`, `status`, `skus[]` (`skuId`, `skuCode`, `attributes`), `primaryImageKey` | `search-service`, `inventory-service`, `pricing-service` |
| `ProductUpdated` | `1` | Product details, status, or SKUs updated | `productId`, `name`, `categoryId`, `status`, `skus[]`, `updatedFields[]` | `search-service`, `cart-service`, `pricing-service` |

### 3.2 Inventory Events (`inventory-service`, topic `ecommerce.inventory.events`)

| Event Type | Version | Trigger | Key Payload Fields | Primary Consumers |
| --- | --- | --- | --- | --- |
| `InventoryReserved` | `1` | Stock successfully reserved for an order | `reservationId`, `orderId`, `items[]` (`skuId`, `quantity`, `warehouseId`), `expiresAt` | `order-service`, `search-service` |
| `InventoryReservationFailed` | `1` | Reservation rejected due to insufficient available stock | `orderId`, `reason` (`INSUFFICIENT_STOCK` / `SKU_NOT_FOUND`), `unavailableSkus[]` (`skuId`, `requested`, `available`) | `order-service` |
| `InventoryReleased` | `1` | Reserved stock released via compensation, cancellation, or TTL expiry | `reservationId`, `orderId`, `items[]` (`skuId`, `quantity`), `releaseReason` | `order-service`, `search-service` |

### 3.3 Order Events (`order-service`, topic `ecommerce.order.events`)

| Event Type | Version | Trigger | Key Payload Fields | Primary Consumers |
| --- | --- | --- | --- | --- |
| `OrderPlaced` | `1` | Checkout initiated and order persisted in `PENDING` | `orderId`, `customerId`, `currency`, `subtotal`, `discountTotal`, `taxTotal`, `shippingTotal`, `grandTotal`, `items[]` (`skuId`, `quantity`, `unitPrice`) | Audit / analytics, Saga tracking |
| `OrderConfirmed` | `1` | Inventory reserved and payment authorized | `orderId`, `customerId`, `shippingAddressSnapshot`, `currency`, `grandTotal`, `items[]`, `paymentId` | `shipping-service`, `cart-service`, `notification-service`, `review-service` |
| `OrderCancelled` | `1` | Order cancelled by Saga compensation, customer, or admin | `orderId`, `customerId`, `reason`, `cancelledBy` (`SYSTEM` / `CUSTOMER` / `ADMIN`), `refundRequired` | `inventory-service`, `payment-service`, `notification-service` |

### 3.4 Payment Events (`payment-service`, topic `ecommerce.payment.events`)

| Event Type | Version | Trigger | Key Payload Fields | Primary Consumers |
| --- | --- | --- | --- | --- |
| `PaymentAuthorized` | `1` | Gateway authorized (or captured) funds for order | `paymentId`, `orderId`, `customerId`, `amount`, `currency`, `provider`, `providerTransactionId`, `authorizedAt` | `order-service`, `notification-service` |
| `PaymentFailed` | `1` | Gateway declined or errored permanently | `paymentId`, `orderId`, `customerId`, `amount`, `currency`, `failureCode`, `failureMessage` | `order-service`, `notification-service` |
| `PaymentRefunded` | `1` | Full or partial refund confirmed by gateway | `refundId`, `paymentId`, `orderId`, `refundAmount`, `currency`, `reason`, `refundedAt` | `order-service`, `notification-service` |

### 3.5 Shipping Events (`shipping-service`, topic `ecommerce.shipping.events`)

| Event Type | Version | Trigger | Key Payload Fields | Primary Consumers |
| --- | --- | --- | --- | --- |
| `ShipmentCreated` | `1` | Shipment booked and tracking number assigned | `shipmentId`, `orderId`, `customerId`, `carrier`, `trackingNumber`, `estimatedDeliveryDate` | `order-service`, `notification-service` |
| `ShipmentDelivered` | `1` | Carrier webhook confirms package delivered | `shipmentId`, `orderId`, `customerId`, `carrier`, `trackingNumber`, `deliveredAt` | `order-service`, `notification-service`, `review-service` |

---

## 4. Schema Evolution & Compatibility Rules

1. **Additive changes only within a version**: Adding optional fields to `payload` keeps `eventVersion = 1` and must use `@JsonIgnoreProperties(ignoreUnknown = true)` on all consumers.
2. **Breaking changes require a new `eventVersion`**: Renaming, removing, or changing semantics/types of existing fields increments `eventVersion` (`2`), with producers supporting dual-publish or consumers supporting both versions during rollout.
3. **Contract tests**: Shared messaging serialization tests ensure `DomainEventEnvelope` round-trips cleanly with ISO-8601 `Instant` and exact `BigDecimal` string/numeric representation.
