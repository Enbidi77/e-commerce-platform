package com.ecommerce.payment.payment.domain;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * Domain aggregate baseline modeling payment authorization, capture, and bounded refunds.
 */
public final class PaymentIntent {

    private final String paymentId;
    private final String orderId;
    private final BigDecimal amount;
    private final String currency;
    private BigDecimal refundedAmount;
    private PaymentStatus status;

    public PaymentIntent(String paymentId, String orderId, BigDecimal amount, String currency) {
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("paymentId must not be blank");
        }
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO-4217 code");
        }
        Currency.getInstance(currency);
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.refundedAmount = BigDecimal.ZERO;
        this.status = PaymentStatus.PENDING;
    }

    public void authorize() {
        if (status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Cannot authorize payment in status " + status);
        }
        this.status = PaymentStatus.AUTHORIZED;
    }

    public void capture() {
        if (status != PaymentStatus.AUTHORIZED) {
            throw new IllegalStateException("Cannot capture payment in status " + status);
        }
        this.status = PaymentStatus.CAPTURED;
    }

    public void refund(BigDecimal refundAmount) {
        if (status != PaymentStatus.CAPTURED && status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new IllegalStateException("Cannot refund payment in status " + status);
        }
        if (refundAmount == null || refundAmount.signum() <= 0) {
            throw new IllegalArgumentException("refundAmount must be positive");
        }
        BigDecimal updatedRefundTotal = refundedAmount.add(refundAmount);
        if (updatedRefundTotal.compareTo(amount) > 0) {
            throw new IllegalStateException("Refund exceeds captured payment amount");
        }
        this.refundedAmount = updatedRefundTotal;
        this.status = updatedRefundTotal.compareTo(amount) == 0
                ? PaymentStatus.REFUNDED
                : PaymentStatus.PARTIALLY_REFUNDED;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getRefundedAmount() {
        return refundedAmount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public enum PaymentStatus {
        PENDING,
        AUTHORIZED,
        CAPTURED,
        PARTIALLY_REFUNDED,
        REFUNDED
    }
}
