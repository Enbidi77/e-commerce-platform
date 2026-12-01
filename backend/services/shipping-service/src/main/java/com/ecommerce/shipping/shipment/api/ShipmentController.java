package com.ecommerce.shipping.shipment.api;

import com.ecommerce.shipping.shipment.application.ShipmentApplicationService;
import com.ecommerce.shipping.shipment.domain.Shipment;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shipping REST API baseline for tracking shipment progress.
 */
@RestController
@RequestMapping("/api/v1/shipments")
public class ShipmentController {

    private final ShipmentApplicationService shipmentService;

    public ShipmentController(ShipmentApplicationService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @GetMapping("/{shipmentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SELLER', 'SUPPORT', 'ADMIN')")
    public ResponseEntity<ShipmentSummaryResponse> getShipment(@PathVariable String shipmentId) {
        return shipmentService.findShipment(shipmentId)
                .map(ShipmentSummaryResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record ShipmentSummaryResponse(
            String shipmentId,
            String orderId,
            String trackingNumber,
            String status) {

        public static ShipmentSummaryResponse from(Shipment shipment) {
            return new ShipmentSummaryResponse(
                    shipment.getShipmentId(),
                    shipment.getOrderId(),
                    shipment.getTrackingNumber(),
                    shipment.getStatus().name());
        }
    }
}
