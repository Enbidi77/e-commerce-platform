package com.ecommerce.search.catalogsearch.domain;

import java.math.BigDecimal;
import java.util.List;

/**
 * Domain query port for the Elasticsearch product projection.
 */
public interface ProductSearchProjection {

    List<IndexedProductSummary> search(SearchQuery query);

    record IndexedProductSummary(
            String productId,
            String skuCode,
            String title,
            BigDecimal unitPrice,
            String currency,
            boolean inStock) {
    }
}
