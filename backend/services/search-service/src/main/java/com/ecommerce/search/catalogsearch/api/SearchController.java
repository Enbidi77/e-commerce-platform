package com.ecommerce.search.catalogsearch.api;

import com.ecommerce.search.catalogsearch.application.CatalogSearchService;
import com.ecommerce.search.catalogsearch.domain.ProductSearchProjection;
import com.ecommerce.search.catalogsearch.domain.SearchQuery;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public product search REST API baseline.
 */
@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final CatalogSearchService searchService;

    public SearchController(CatalogSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public SearchResponse search(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        SearchQuery query = new SearchQuery(q, page, size, minPrice, maxPrice);
        List<ProductSearchProjection.IndexedProductSummary> items = searchService.executeSearch(query);
        return new SearchResponse(items, page, size, items.size());
    }

    public record SearchResponse(
            List<ProductSearchProjection.IndexedProductSummary> items,
            int page,
            int size,
            long totalElements) {
    }
}
