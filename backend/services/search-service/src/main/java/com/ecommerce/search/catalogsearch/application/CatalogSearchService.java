package com.ecommerce.search.catalogsearch.application;

import com.ecommerce.search.catalogsearch.domain.ProductSearchProjection;
import com.ecommerce.search.catalogsearch.domain.SearchQuery;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Application service for faceted product discovery queries.
 */
@Service
public class CatalogSearchService {

    private final ProductSearchProjection searchProjection;

    public CatalogSearchService(ProductSearchProjection searchProjection) {
        this.searchProjection = searchProjection;
    }

    public List<ProductSearchProjection.IndexedProductSummary> executeSearch(SearchQuery query) {
        return searchProjection.search(query);
    }
}
