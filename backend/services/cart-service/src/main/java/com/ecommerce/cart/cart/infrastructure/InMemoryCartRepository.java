package com.ecommerce.cart.cart.infrastructure;

import com.ecommerce.cart.cart.domain.CartRepository;
import com.ecommerce.cart.cart.domain.ShoppingCart;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory cart adapter; backed by Redis keyspace {@code cart:{ownerKey}} in Phase 2.
 */
@Repository
public class InMemoryCartRepository implements CartRepository {

    private final Map<String, ShoppingCart> store = new ConcurrentHashMap<>();

    @Override
    public Optional<ShoppingCart> findByOwnerKey(String ownerKey) {
        return Optional.ofNullable(store.get(ownerKey));
    }

    @Override
    public ShoppingCart save(ShoppingCart cart) {
        store.put(cart.getOwnerKey(), cart);
        return cart;
    }
}
