package com.ecommerce.catalog.product.api;

import com.ecommerce.catalog.product.application.ProductCatalogService;
import com.ecommerce.catalog.product.domain.ProductItem;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catalog REST API baseline supporting public product reads and seller-protected mutations.
 */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductCatalogService catalogService;

    public ProductController(ProductCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<ProductSummaryResponse> listProducts() {
        return catalogService.listProducts().stream()
                .map(ProductSummaryResponse::from)
                .toList();
    }

    @PostMapping("/validate-access")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public AccessCheckResponse verifySellerWriteAccess() {
        return new AccessCheckResponse("seller-write-authorized");
    }

    public record ProductSummaryResponse(
            String productId,
            String skuCode,
            String title,
            BigDecimal basePrice,
            String currency) {

        public static ProductSummaryResponse from(ProductItem item) {
            return new ProductSummaryResponse(
                    item.getProductId(),
                    item.getSkuCode(),
                    item.getTitle(),
                    item.getBasePrice(),
                    item.getCurrency());
        }
    }

    public record AccessCheckResponse(String status) {
    }
}
