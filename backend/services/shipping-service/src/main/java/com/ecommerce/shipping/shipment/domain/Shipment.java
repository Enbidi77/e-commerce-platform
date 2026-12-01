package com.ecommerce.shipping.shipment.domain;

/**
 * Domain aggregate baseline modeling shipment lifecycle state transitions.
 */
public final class Shipment {

    private final String shipmentId;
    private final String orderId;
    private String trackingNumber;
    private ShipmentStatus status;

    public Shipment(String shipmentId, String orderId) {
        if (shipmentId == null || shipmentId.isBlank()) {
            throw new IllegalArgumentException("shipmentId must not be blank");
        }
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
        this.shipmentId = shipmentId;
        this.orderId = orderId;
        this.status = ShipmentStatus.PENDING;
    }

    public void createLabel(String trackingNumber) {
        if (status != ShipmentStatus.PENDING) {
            throw new IllegalStateException("Cannot create label in status " + status);
        }
        if (trackingNumber == null || trackingNumber.isBlank()) {
            throw new IllegalArgumentException("trackingNumber must not be blank");
        }
        this.trackingNumber = trackingNumber;
        this.status = ShipmentStatus.LABEL_CREATED;
    }

    public void markInTransit() {
        if (status != ShipmentStatus.LABEL_CREATED) {
            throw new IllegalStateException("Cannot mark in transit from status " + status);
        }
        this.status = ShipmentStatus.IN_TRANSIT;
    }

    public void markDelivered() {
        if (status != ShipmentStatus.IN_TRANSIT) {
            throw new IllegalStateException("Cannot mark delivered from status " + status);
        }
        this.status = ShipmentStatus.DELIVERED;
    }

    public String getShipmentId() {
        return shipmentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public enum ShipmentStatus {
        PENDING,
        LABEL_CREATED,
        IN_TRANSIT,
        DELIVERED
    }
}
