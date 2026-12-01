package com.ecommerce.inventory.stock.api;

import com.ecommerce.inventory.stock.application.StockReservationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inventory REST API baseline for stock availability checks.
 */
@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final StockReservationService stockService;

    public InventoryController(StockReservationService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/{skuCode}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SELLER', 'SUPPORT', 'ADMIN')")
    public StockAvailabilityResponse getAvailability(@PathVariable String skuCode) {
        return stockService.findStock(skuCode)
                .map(stock -> new StockAvailabilityResponse(
                        stock.getSkuCode(),
                        stock.getAvailableQuantity(),
                        stock.getAvailableQuantity() > 0))
                .orElse(new StockAvailabilityResponse(skuCode, 0, false));
    }

    public record StockAvailabilityResponse(
            String skuCode,
            int availableQuantity,
            boolean inStock) {
    }
}
