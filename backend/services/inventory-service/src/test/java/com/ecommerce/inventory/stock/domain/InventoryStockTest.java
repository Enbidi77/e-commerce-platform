package com.ecommerce.inventory.stock.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class InventoryStockTest {

    @Test
    void reservesAndReleasesStockConservatively() {
        InventoryStock stock = new InventoryStock("SKU-100", 10, 0);

        stock.reserve(4);
        assertThat(stock.getAvailableQuantity()).isEqualTo(6);
        assertThat(stock.getReservedQuantity()).isEqualTo(4);

        stock.release(2);
        assertThat(stock.getAvailableQuantity()).isEqualTo(8);
        assertThat(stock.getReservedQuantity()).isEqualTo(2);

        stock.commitReserved(2);
        assertThat(stock.getAvailableQuantity()).isEqualTo(8);
        assertThat(stock.getReservedQuantity()).isZero();
    }

    @Test
    void rejectsReservationExceedingAvailableStock() {
        InventoryStock stock = new InventoryStock("SKU-100", 2, 0);

        assertThatThrownBy(() -> stock.reserve(3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");
    }
}
