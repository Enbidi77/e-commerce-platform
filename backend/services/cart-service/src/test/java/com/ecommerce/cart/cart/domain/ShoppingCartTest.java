package com.ecommerce.cart.cart.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ShoppingCartTest {

    @Test
    void accumulatesItemQuantitiesAndComputesExactBigDecimalSubtotal() {
        ShoppingCart cart = new ShoppingCart("cust-1", "USD");

        cart.addItem("SKU-A", 2, new BigDecimal("19.99"));
        cart.addItem("SKU-A", 1, new BigDecimal("19.99"));
        cart.addItem("SKU-B", 1, new BigDecimal("5.50"));

        assertThat(cart.getItems().get("SKU-A").quantity()).isEqualTo(3);
        assertThat(cart.calculateSubtotal()).isEqualByComparingTo("65.47");
    }

    @Test
    void rejectsQuantityExceedingMaximumAllowedPerSku() {
        ShoppingCart cart = new ShoppingCart("cust-1", "USD");

        assertThatThrownBy(() -> cart.addItem("SKU-A", 100, new BigDecimal("10.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 99");
    }
}
