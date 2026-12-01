package com.ecommerce.inventory.stock.application;

import com.ecommerce.inventory.stock.domain.InventoryStock;
import com.ecommerce.inventory.stock.domain.InventoryStockRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Application service for stock visibility and reservation operations.
 */
@Service
public class StockReservationService {

    private final InventoryStockRepository repository;

    public StockReservationService(InventoryStockRepository repository) {
        this.repository = repository;
    }

    public Optional<InventoryStock> findStock(String skuCode) {
        return repository.findBySkuCode(skuCode);
    }
}
