package com.ecommerce.catalog.product.domain;

import java.util.List;

/**
 * Domain repository port for catalog product queries and persistence.
 */
public interface ProductCatalogRepository {

    List<ProductItem> findAll();

    ProductItem save(ProductItem item);
}
