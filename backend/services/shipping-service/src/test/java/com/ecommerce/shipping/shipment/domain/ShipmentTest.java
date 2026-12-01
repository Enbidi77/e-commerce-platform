package com.ecommerce.shipping.shipment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ShipmentTest {

    @Test
    void transitionsThroughLabelInTransitAndDelivered() {
        Shipment shipment = new Shipment("ship-1", "ord-1");

        shipment.createLabel("TRK-123456");
        shipment.markInTransit();
        shipment.markDelivered();

        assertThat(shipment.getStatus()).isEqualTo(Shipment.ShipmentStatus.DELIVERED);
        assertThat(shipment.getTrackingNumber()).isEqualTo("TRK-123456");
    }

    @Test
    void rejectsDirectDeliveryWithoutTransitStep() {
        Shipment shipment = new Shipment("ship-2", "ord-2");
        shipment.createLabel("TRK-999");

        assertThatThrownBy(shipment::markDelivered)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot mark delivered");
    }
}
