# Checkout Saga & Core State Machines

This document visualizes the lifecycle state machines for the four stateful checkout aggregates—**Order**, **InventoryReservation**, **Payment**, and **Shipment**—followed by the end-to-end checkout orchestration sequence.

---

## 1. Order State Machine (`order-service`)

```mermaid
stateDiagram-v2
    [*] --> PENDING : Checkout initiated (OrderPlaced)
    PENDING --> INVENTORY_RESERVED : Stock reserved
    PENDING --> CANCELLED : Stock unavailable (OrderCancelled)
    INVENTORY_RESERVED --> CONFIRMED : Payment authorized (OrderConfirmed)
    INVENTORY_RESERVED --> CANCELLED : Payment failed or timeout / release stock (OrderCancelled)
    CONFIRMED --> FULFILLING : Shipment created
    FULFILLING --> DELIVERED : Shipment delivered
    CONFIRMED --> CANCELLED : Pre-shipment cancel / refund triggered (OrderCancelled)
    DELIVERED --> REFUNDED : Return & refund completed
    CANCELLED --> [*]
    DELIVERED --> [*]
    REFUNDED --> [*]
```

---

## 2. InventoryReservation State Machine (`inventory-service`)

```mermaid
stateDiagram-v2
    [*] --> RESERVED : Reserve stock with TTL (InventoryReserved)
    [*] --> REJECTED : Insufficient stock (InventoryReservationFailed)
    RESERVED --> COMMITTED : Order confirmed / stock deducted
    RESERVED --> RELEASED : Order cancelled or compensation (InventoryReleased)
    RESERVED --> EXPIRED : Reservation TTL elapsed / sweep restores stock (InventoryReleased)
    COMMITTED --> [*]
    RELEASED --> [*]
    EXPIRED --> [*]
    REJECTED --> [*]
```

---

## 3. Payment State Machine (`payment-service`)

```mermaid
stateDiagram-v2
    [*] --> INITIATED : Create payment intent
    INITIATED --> AUTHORIZED : Gateway authorization succeeds (PaymentAuthorized)
    INITIATED --> FAILED : Gateway decline or error (PaymentFailed)
    AUTHORIZED --> CAPTURED : Funds captured
    AUTHORIZED --> VOIDED : Voided before capture
    CAPTURED --> PARTIALLY_REFUNDED : Partial refund (PaymentRefunded)
    CAPTURED --> REFUNDED : Full refund (PaymentRefunded)
    PARTIALLY_REFUNDED --> REFUNDED : Remaining balance refunded (PaymentRefunded)
    FAILED --> [*]
    VOIDED --> [*]
    REFUNDED --> [*]
```

---

## 4. Shipment State Machine (`shipping-service`)

```mermaid
stateDiagram-v2
    [*] --> PENDING : OrderConfirmed received
    PENDING --> LABEL_CREATED : Carrier label issued (ShipmentCreated)
    LABEL_CREATED --> IN_TRANSIT : Carrier pickup scan
    IN_TRANSIT --> OUT_FOR_DELIVERY : Local hub scan
    OUT_FOR_DELIVERY --> DELIVERED : Proof of delivery (ShipmentDelivered)
    IN_TRANSIT --> DELIVERY_FAILED : Undeliverable / returned
    DELIVERY_FAILED --> IN_TRANSIT : Redelivery scheduled
    DELIVERED --> [*]
```

---

## 5. End-to-End Checkout & Recovery Sequence

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant GW as api-gateway
    participant Order as order-service
    participant Inv as inventory-service
    participant Pay as payment-service
    participant Outbox as Outbox Relay / Kafka
    participant Ship as shipping-service
    participant Notif as notification-service

    User->>GW: POST /api/v1/orders (Idempotency-Key)
    GW->>Order: Authenticated request (JWT)
    Order->>Order: Validate Idempotency-Key & calculate authoritative snapshot
    Order->>Order: Save Order(PENDING) + Outbox(OrderPlaced)
    Order->>Inv: POST /internal/v1/reservations (orderId)
    Inv-->>Order: 201 RESERVED
    Order->>Order: Update Order(INVENTORY_RESERVED)
    Order->>Pay: POST /internal/v1/payments/authorize (orderId)

    alt Authorization Succeeded
        Pay-->>Order: 200 AUTHORIZED
        Order->>Inv: POST /internal/v1/reservations/{id}/commit
        Inv-->>Order: 200 COMMITTED
        Order->>Order: Save Order(CONFIRMED) + Outbox(OrderConfirmed)
        Order-->>GW: 201 Created
        GW-->>User: 201 Created
        Outbox->>Ship: OrderConfirmed -> Create Shipment
        Outbox->>Notif: OrderConfirmed -> Send Confirmation
    else Authorization Failed or Timed Out
        Pay-->>Order: 402 / 504
        Order->>Inv: POST /internal/v1/reservations/{id}/release
        Inv-->>Order: 200 RELEASED
        Order->>Order: Save Order(CANCELLED) + Outbox(OrderCancelled)
        Order-->>GW: 422 / 503 Problem Details
        GW-->>User: Error response
        Outbox->>Notif: OrderCancelled -> Send Failure Notice
    end
```
