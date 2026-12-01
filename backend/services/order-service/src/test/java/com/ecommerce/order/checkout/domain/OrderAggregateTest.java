package com.ecommerce.order.checkout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderAggregateTest {

    @Test
    void enforcesValidCheckoutSagaStateTransitions() {
        OrderAggregate order = new OrderAggregate("ord-1", "cust-1", new BigDecimal("149.50"), "USD");

        assertThat(order.getStatus()).isEqualTo(OrderAggregate.OrderStatus.PENDING);
        order.markInventoryReserved();
        order.markPaymentAuthorized();
        order.confirm();
        assertThat(order.getStatus()).isEqualTo(OrderAggregate.OrderStatus.CONFIRMED);
        assertThat(order.isOwnedBy("cust-1")).isTrue();
    }

    @Test
    void rejectsConfirmationWithoutPaymentAuthorization() {
        OrderAggregate order = new OrderAggregate("ord-2", "cust-1", new BigDecimal("49.00"), "USD");

        assertThatThrownBy(order::confirm)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot transition order");
    }
}
