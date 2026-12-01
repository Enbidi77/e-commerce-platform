package com.ecommerce.cart.cart.domain;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Domain aggregate baseline for a shopper's cart enforcing quantity limits and BigDecimal subtotals.
 */
public final class ShoppingCart {

    public static final int MAX_ITEM_QUANTITY = 99;

    private final String ownerKey;
    private final String currency;
    private final Map<String, CartItem> items = new LinkedHashMap<>();

    public ShoppingCart(String ownerKey, String currency) {
        if (ownerKey == null || ownerKey.isBlank()) {
            throw new IllegalArgumentException("ownerKey must not be blank");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO-4217 code");
        }
        this.ownerKey = ownerKey;
        this.currency = currency;
    }

    public void addItem(String skuCode, int quantity, BigDecimal unitPrice) {
        if (skuCode == null || skuCode.isBlank()) {
            throw new IllegalArgumentException("skuCode must not be blank");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("unitPrice must be non-negative");
        }
        int existingQty = items.containsKey(skuCode) ? items.get(skuCode).quantity() : 0;
        int updatedQty = existingQty + quantity;
        if (quantity <= 0 || updatedQty > MAX_ITEM_QUANTITY) {
            throw new IllegalArgumentException("Item quantity must be between 1 and " + MAX_ITEM_QUANTITY);
        }
        items.put(skuCode, new CartItem(skuCode, updatedQty, unitPrice));
    }

    public BigDecimal calculateSubtotal() {
        return items.values().stream()
                .map(CartItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getOwnerKey() {
        return ownerKey;
    }

    public String getCurrency() {
        return currency;
    }

    public Map<String, CartItem> getItems() {
        return Collections.unmodifiableMap(items);
    }

    public record CartItem(String skuCode, int quantity, BigDecimal unitPrice) {

        public BigDecimal lineTotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }
}
