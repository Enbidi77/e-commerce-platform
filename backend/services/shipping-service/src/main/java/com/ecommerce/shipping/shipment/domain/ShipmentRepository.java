package com.ecommerce.shipping.shipment.domain;

import java.util.Optional;

/**
 * Domain repository port for shipment tracking records.
 */
public interface ShipmentRepository {

    Optional<Shipment> findByShipmentId(String shipmentId);

    Shipment save(Shipment shipment);
}
