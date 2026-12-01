package com.ecommerce.catalog.product.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * Domain entity baseline representing a catalog SKU owned by a marketplace seller.
 */
public final class ProductItem {

    private final String productId;
    private final String skuCode;
    private final String title;
    private final String sellerId;
    private final BigDecimal basePrice;
    private final String currency;

    public ProductItem(
            String productId,
            String skuCode,
            String title,
            String sellerId,
            BigDecimal basePrice,
            String currency) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId must not be blank");
        }
        if (skuCode == null || skuCode.isBlank()) {
            throw new IllegalArgumentException("skuCode must not be blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (sellerId == null || sellerId.isBlank()) {
            throw new IllegalArgumentException("sellerId must not be blank");
        }
        if (basePrice == null || basePrice.signum() < 0) {
            throw new IllegalArgumentException("basePrice must be non-negative");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO-4217 code");
        }
        Currency.getInstance(currency);
        this.productId = productId;
        this.skuCode = skuCode;
        this.title = title;
        this.sellerId = sellerId;
        this.basePrice = basePrice;
        this.currency = currency;
    }

    public boolean isOwnedBySeller(String candidateSellerId) {
        return Objects.equals(this.sellerId, candidateSellerId);
    }

    public String getProductId() {
        return productId;
    }

    public String getSkuCode() {
        return skuCode;
    }

    public String getTitle() {
        return title;
    }

    public String getSellerId() {
        return sellerId;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public String getCurrency() {
        return currency;
    }
}
