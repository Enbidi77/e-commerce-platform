package com.ecommerce.search.catalogsearch.domain;

import java.math.BigDecimal;

/**
 * Domain value object enforcing pagination caps and BigDecimal price filter invariants.
 */
public record SearchQuery(
        String keyword,
        int page,
        int size,
        BigDecimal minPrice,
        BigDecimal maxPrice) {

    public static final int MAX_PAGE_SIZE = 100;

    public SearchQuery {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size <= 0 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (minPrice != null && minPrice.signum() < 0) {
            throw new IllegalArgumentException("minPrice must be non-negative");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new IllegalArgumentException("maxPrice must be non-negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice must not exceed maxPrice");
        }
    }
}
