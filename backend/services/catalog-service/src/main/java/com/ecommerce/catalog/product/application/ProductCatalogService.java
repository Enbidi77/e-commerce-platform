package com.ecommerce.catalog.product.application;

import com.ecommerce.catalog.product.domain.ProductCatalogRepository;
import com.ecommerce.catalog.product.domain.ProductItem;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Application service for catalog product listing and management.
 */
@Service
public class ProductCatalogService {

    private final ProductCatalogRepository repository;

    public ProductCatalogService(ProductCatalogRepository repository) {
        this.repository = repository;
    }

    public List<ProductItem> listProducts() {
        return repository.findAll();
    }
}
