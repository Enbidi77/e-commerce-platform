package com.ecommerce.promotion.campaign.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Domain entity baseline for promotional coupon campaigns enforcing redemption and discount invariants.
 */
public final class PromoCampaign {

    private final String code;
    private final BigDecimal discountAmount;
    private final int maxRedemptions;
    private int currentRedemptions;

    public PromoCampaign(String code, BigDecimal discountAmount, int maxRedemptions, int currentRedemptions) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Promo code must not be blank");
        }
        if (discountAmount == null || discountAmount.signum() <= 0) {
            throw new IllegalArgumentException("discountAmount must be positive");
        }
        if (maxRedemptions <= 0 || currentRedemptions < 0 || currentRedemptions > maxRedemptions) {
            throw new IllegalArgumentException("Invalid redemption bounds");
        }
        this.code = code;
        this.discountAmount = discountAmount;
        this.maxRedemptions = maxRedemptions;
        this.currentRedemptions = currentRedemptions;
    }

    public BigDecimal applyFixedDiscount(BigDecimal orderTotal) {
        if (orderTotal == null || orderTotal.signum() < 0) {
            throw new IllegalArgumentException("orderTotal must be non-negative");
        }
        if (currentRedemptions >= maxRedemptions) {
            throw new IllegalStateException("Promo campaign " + code + " has reached redemption limit");
        }
        BigDecimal discounted = orderTotal.subtract(discountAmount).max(BigDecimal.ZERO);
        return discounted.setScale(2, RoundingMode.HALF_UP);
    }

    public String getCode() {
        return code;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public int getMaxRedemptions() {
        return maxRedemptions;
    }

    public int getCurrentRedemptions() {
        return currentRedemptions;
    }
}
