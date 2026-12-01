package com.ecommerce.shipping.shipment.infrastructure;

import com.ecommerce.shipping.shipment.domain.Shipment;
import com.ecommerce.shipping.shipment.domain.ShipmentRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory shipment adapter; replaced by PostgreSQL/JPA + transactional outbox in Phase 4.
 */
@Repository
public class InMemoryShipmentRepository implements ShipmentRepository {

    private final Map<String, Shipment> store = new ConcurrentHashMap<>();

    @Override
    public Optional<Shipment> findByShipmentId(String shipmentId) {
        return Optional.ofNullable(store.get(shipmentId));
    }

    @Override
    public Shipment save(Shipment shipment) {
        store.put(shipment.getShipmentId(), shipment);
        return shipment;
    }
}
