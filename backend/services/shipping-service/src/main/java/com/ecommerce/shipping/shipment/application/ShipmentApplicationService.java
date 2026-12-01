package com.ecommerce.shipping.shipment.application;

import com.ecommerce.shipping.shipment.domain.Shipment;
import com.ecommerce.shipping.shipment.domain.ShipmentRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Application service for shipment lookup and carrier event processing.
 */
@Service
public class ShipmentApplicationService {

    private final ShipmentRepository repository;

    public ShipmentApplicationService(ShipmentRepository repository) {
        this.repository = repository;
    }

    public Optional<Shipment> findShipment(String shipmentId) {
        return repository.findByShipmentId(shipmentId);
    }
}
