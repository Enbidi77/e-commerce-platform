package com.ecommerce.pricing.price.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/**
 * Immutable BigDecimal price quote with deterministic tax calculation.
 */
public record PriceQuote(
        String skuCode,
        BigDecimal unitAmount,
        String currency) {

    public PriceQuote {
        if (skuCode == null || skuCode.isBlank()) {
            throw new IllegalArgumentException("skuCode must not be blank");
        }
        if (unitAmount == null || unitAmount.signum() < 0) {
            throw new IllegalArgumentException("unitAmount must be non-negative");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO-4217 code");
        }
        Currency.getInstance(currency);
    }

    public BigDecimal calculateTax(BigDecimal taxRate) {
        if (taxRate == null || taxRate.signum() < 0) {
            throw new IllegalArgumentException("taxRate must be non-negative");
        }
        return unitAmount.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateGrossTotal(BigDecimal taxRate) {
        return unitAmount.add(calculateTax(taxRate)).setScale(2, RoundingMode.HALF_UP);
    }
}
