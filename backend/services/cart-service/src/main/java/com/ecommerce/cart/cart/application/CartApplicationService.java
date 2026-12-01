package com.ecommerce.cart.cart.application;

import com.ecommerce.cart.cart.domain.CartRepository;
import com.ecommerce.cart.cart.domain.ShoppingCart;
import org.springframework.stereotype.Service;

/**
 * Application use-case service for shopper cart retrieval and updates.
 */
@Service
public class CartApplicationService {

    private final CartRepository cartRepository;

    public CartApplicationService(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    public ShoppingCart getOrCreateCart(String ownerKey) {
        return cartRepository.findByOwnerKey(ownerKey)
                .orElseGet(() -> cartRepository.save(new ShoppingCart(ownerKey, "USD")));
    }
}
