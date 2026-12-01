package com.ecommerce.catalog.product.infrastructure;

import com.ecommerce.catalog.product.domain.ProductCatalogRepository;
import com.ecommerce.catalog.product.domain.ProductItem;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory catalog adapter; replaced by PostgreSQL/JPA in Phase 2.
 */
@Repository
public class InMemoryProductCatalogRepository implements ProductCatalogRepository {

    private final Map<String, ProductItem> store = new ConcurrentHashMap<>();

    @Override
    public List<ProductItem> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public ProductItem save(ProductItem item) {
        store.put(item.getProductId(), item);
        return item;
    }
}
