package com.ecommerce.search.catalogsearch.infrastructure;

import com.ecommerce.search.catalogsearch.domain.ProductSearchProjection;
import com.ecommerce.search.catalogsearch.domain.SearchQuery;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 search projection stub; backed by Elasticsearch index alias {@code products} in Phase 2.
 */
@Repository
public class InMemorySearchProjectionAdapter implements ProductSearchProjection {

    @Override
    public List<IndexedProductSummary> search(SearchQuery query) {
        return List.of();
    }
}
