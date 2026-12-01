package com.ecommerce.order.checkout.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * Domain aggregate baseline modeling the checkout Saga order state machine and BigDecimal totals.
 */
public final class OrderAggregate {

    private final String orderId;
    private final String customerId;
    private final BigDecimal totalAmount;
    private final String currency;
    private OrderStatus status;

    public OrderAggregate(String orderId, String customerId, BigDecimal totalAmount, String currency) {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId must not be blank");
        }
        if (totalAmount == null || totalAmount.signum() < 0) {
            throw new IllegalArgumentException("totalAmount must be non-negative");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO-4217 code");
        }
        Currency.getInstance(currency);
        this.orderId = orderId;
        this.customerId = customerId;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.status = OrderStatus.PENDING;
    }

    public void markInventoryReserved() {
        requireStatus(OrderStatus.PENDING, OrderStatus.INVENTORY_RESERVED);
        this.status = OrderStatus.INVENTORY_RESERVED;
    }

    public void markPaymentAuthorized() {
        requireStatus(OrderStatus.INVENTORY_RESERVED, OrderStatus.PAYMENT_AUTHORIZED);
        this.status = OrderStatus.PAYMENT_AUTHORIZED;
    }

    public void confirm() {
        requireStatus(OrderStatus.PAYMENT_AUTHORIZED, OrderStatus.CONFIRMED);
        this.status = OrderStatus.CONFIRMED;
    }

    public void cancel() {
        if (status == OrderStatus.CONFIRMED || status == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel order in status " + status);
        }
        this.status = OrderStatus.CANCELLED;
    }

    public boolean isOwnedBy(String candidateCustomerId) {
        return Objects.equals(this.customerId, candidateCustomerId);
    }

    private void requireStatus(OrderStatus expected, OrderStatus target) {
        if (this.status != expected) {
            throw new IllegalStateException("Cannot transition order from " + status + " to " + target);
        }
    }

    public String getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public enum OrderStatus {
        PENDING,
        INVENTORY_RESERVED,
        PAYMENT_AUTHORIZED,
        CONFIRMED,
        CANCELLED
    }
}
