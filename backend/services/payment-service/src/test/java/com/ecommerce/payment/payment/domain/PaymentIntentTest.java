package com.ecommerce.payment.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaymentIntentTest {

    @Test
    void enforcesAuthorizeCaptureAndBoundedPartialRefund() {
        PaymentIntent intent = new PaymentIntent("pay-1", "ord-1", new BigDecimal("100.00"), "USD");

        intent.authorize();
        intent.capture();
        intent.refund(new BigDecimal("40.00"));

        assertThat(intent.getStatus()).isEqualTo(PaymentIntent.PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(intent.getRefundedAmount()).isEqualByComparingTo("40.00");

        intent.refund(new BigDecimal("60.00"));
        assertThat(intent.getStatus()).isEqualTo(PaymentIntent.PaymentStatus.REFUNDED);
    }

    @Test
    void rejectsRefundExceedingCapturedAmount() {
        PaymentIntent intent = new PaymentIntent("pay-2", "ord-2", new BigDecimal("50.00"), "USD");
        intent.authorize();
        intent.capture();

        assertThatThrownBy(() -> intent.refund(new BigDecimal("50.01")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("exceeds captured payment amount");
    }
}
