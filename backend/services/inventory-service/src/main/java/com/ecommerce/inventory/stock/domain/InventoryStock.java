package com.ecommerce.inventory.stock.domain;

/**
 * Domain aggregate baseline tracking available and reserved SKU stock invariants.
 */
public final class InventoryStock {

    private final String skuCode;
    private int availableQuantity;
    private int reservedQuantity;

    public InventoryStock(String skuCode, int availableQuantity, int reservedQuantity) {
        if (skuCode == null || skuCode.isBlank()) {
            throw new IllegalArgumentException("skuCode must not be blank");
        }
        if (availableQuantity < 0 || reservedQuantity < 0) {
            throw new IllegalArgumentException("Stock quantities must be non-negative");
        }
        this.skuCode = skuCode;
        this.availableQuantity = availableQuantity;
        this.reservedQuantity = reservedQuantity;
    }

    public void reserve(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Reserve quantity must be positive");
        }
        if (quantity > availableQuantity) {
            throw new IllegalStateException("Insufficient stock for SKU " + skuCode);
        }
        this.availableQuantity -= quantity;
        this.reservedQuantity += quantity;
    }

    public void release(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Release quantity must be positive");
        }
        if (quantity > reservedQuantity) {
            throw new IllegalStateException("Cannot release more than reserved quantity for SKU " + skuCode);
        }
        this.reservedQuantity -= quantity;
        this.availableQuantity += quantity;
    }

    public void commitReserved(int quantity) {
        if (quantity <= 0 || quantity > reservedQuantity) {
            throw new IllegalStateException("Cannot commit invalid reserved quantity for SKU " + skuCode);
        }
        this.reservedQuantity -= quantity;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getReservedQuantity() {
        return reservedQuantity;
    }
}
