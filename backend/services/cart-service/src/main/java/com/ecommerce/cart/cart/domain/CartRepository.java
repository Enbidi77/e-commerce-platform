package com.ecommerce.cart.cart.domain;

import java.util.Optional;

/**
 * Domain repository port for shopping cart persistence (Redis primary in production).
 */
public interface CartRepository {

    Optional<ShoppingCart> findByOwnerKey(String ownerKey);

    ShoppingCart save(ShoppingCart cart);
}
