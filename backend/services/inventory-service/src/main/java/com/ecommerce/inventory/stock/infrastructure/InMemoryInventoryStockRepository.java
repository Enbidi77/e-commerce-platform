package com.ecommerce.inventory.stock.infrastructure;

import com.ecommerce.inventory.stock.domain.InventoryStock;
import com.ecommerce.inventory.stock.domain.InventoryStockRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory inventory adapter; replaced by PostgreSQL/JPA with optimistic locking in Phase 2.
 */
@Repository
public class InMemoryInventoryStockRepository implements InventoryStockRepository {

    private final Map<String, InventoryStock> store = new ConcurrentHashMap<>();

    @Override
    public Optional<InventoryStock> findBySkuCode(String skuCode) {
        return Optional.ofNullable(store.get(skuCode));
    }

    @Override
    public InventoryStock save(InventoryStock stock) {
        store.put(stock.getSkuCode(), stock);
        return stock;
    }
}
