package com.ecommerce.pricing.price.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PriceQuoteTest {

    @Test
    void computesTaxAndGrossTotalWithHalfUpRounding() {
        PriceQuote quote = new PriceQuote("SKU-100", new BigDecimal("99.95"), "USD");

        assertThat(quote.calculateTax(new BigDecimal("0.0825"))).isEqualByComparingTo("8.25");
        assertThat(quote.calculateGrossTotal(new BigDecimal("0.0825"))).isEqualByComparingTo("108.20");
    }

    @Test
    void rejectsNegativeUnitAmountOrInvalidCurrency() {
        assertThatThrownBy(() -> new PriceQuote("SKU-100", new BigDecimal("-1.00"), "USD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unitAmount");

        assertThatThrownBy(() -> new PriceQuote("SKU-100", new BigDecimal("10.00"), "ZZZ"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
