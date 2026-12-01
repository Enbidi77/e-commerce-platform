package com.ecommerce.promotion.campaign.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PromoCampaignTest {

    @Test
    void capsFixedDiscountAtZeroPayableAmount() {
        PromoCampaign promo = new PromoCampaign("SAVE20", new BigDecimal("20.00"), 100, 10);

        assertThat(promo.applyFixedDiscount(new BigDecimal("50.00"))).isEqualByComparingTo("30.00");
        assertThat(promo.applyFixedDiscount(new BigDecimal("12.50"))).isEqualByComparingTo("0.00");
    }

    @Test
    void rejectsDiscountWhenRedemptionLimitReached() {
        PromoCampaign exhausted = new PromoCampaign("LIMITED", new BigDecimal("10.00"), 5, 5);

        assertThatThrownBy(() -> exhausted.applyFixedDiscount(new BigDecimal("40.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("redemption limit");
    }
}
