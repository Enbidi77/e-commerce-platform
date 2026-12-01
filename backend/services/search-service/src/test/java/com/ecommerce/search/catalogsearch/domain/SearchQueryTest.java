package com.ecommerce.search.catalogsearch.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SearchQueryTest {

    @Test
    void acceptsValidPaginatedPriceFilteredQuery() {
        SearchQuery query = new SearchQuery(
                "keyboard",
                0,
                20,
                new BigDecimal("10.00"),
                new BigDecimal("200.00"));

        assertThat(query.size()).isEqualTo(20);
        assertThat(query.minPrice()).isEqualByComparingTo("10.00");
    }

    @Test
    void rejectsOversizedPageAndInvertedPriceBounds() {
        assertThatThrownBy(() -> new SearchQuery("keyboard", 0, 101, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 100");

        assertThatThrownBy(() -> new SearchQuery(
                "keyboard",
                0,
                20,
                new BigDecimal("100.00"),
                new BigDecimal("50.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minPrice");
    }
}
