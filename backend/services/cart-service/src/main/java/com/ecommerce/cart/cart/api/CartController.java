package com.ecommerce.cart.cart.api;

import com.ecommerce.cart.cart.application.CartApplicationService;
import com.ecommerce.cart.cart.domain.ShoppingCart;
import com.ecommerce.common.security.SecurityContextHelper;
import java.math.BigDecimal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cart REST API baseline for authenticated shopper carts.
 */
@RestController
@RequestMapping("/api/v1/carts")
public class CartController {

    private final CartApplicationService cartService;

    public CartController(CartApplicationService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CartSummaryResponse myCart() {
        String subject = SecurityContextHelper.requireSubject();
        ShoppingCart cart = cartService.getOrCreateCart(subject);
        return new CartSummaryResponse(
                cart.getOwnerKey(),
                cart.getCurrency(),
                cart.getItems().size(),
                cart.calculateSubtotal());
    }

    public record CartSummaryResponse(
            String ownerKey,
            String currency,
            int itemCount,
            BigDecimal subtotal) {
    }
}
