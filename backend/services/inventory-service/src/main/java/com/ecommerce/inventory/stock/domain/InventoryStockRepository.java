package com.ecommerce.inventory.stock.domain;

import java.util.Optional;

/**
 * Domain repository port for warehouse SKU stock records.
 */
public interface InventoryStockRepository {

    Optional<InventoryStock> findBySkuCode(String skuCode);

    InventoryStock save(InventoryStock stock);
}
