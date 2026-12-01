package com.ecommerce.catalog.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductItemTest {

    @Test
    void enforcesSellerOwnershipAndBigDecimalPrice() {
        ProductItem item = new ProductItem(
                "prod-1",
                "SKU-100",
                "Mechanical Keyboard",
                "seller-42",
                new BigDecimal("129.99"),
                "USD");

        assertThat(item.isOwnedBySeller("seller-42")).isTrue();
        assertThat(item.isOwnedBySeller("seller-99")).isFalse();
        assertThat(item.getBasePrice()).isEqualByComparingTo("129.99");
    }

    @Test
    void rejectsNegativePrice() {
        assertThatThrownBy(() -> new ProductItem(
                "prod-1",
                "SKU-100",
                "Mechanical Keyboard",
                "seller-42",
                new BigDecimal("-0.01"),
                "USD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("basePrice");
    }
}
