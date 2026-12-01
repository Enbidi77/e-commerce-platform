package com.ecommerce.order.checkout.api;

import com.ecommerce.order.checkout.application.OrderCheckoutService;
import com.ecommerce.order.checkout.domain.OrderAggregate;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Order REST API baseline enforcing role-based and customer resource-ownership checks.
 */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderCheckoutService orderService;

    public OrderController(OrderCheckoutService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SUPPORT', 'ADMIN')")
    public ResponseEntity<OrderSummaryResponse> getOrder(
            @PathVariable String orderId,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        return orderService.findOrder(orderId)
                .map(order -> {
                    boolean privileged = authentication.getAuthorities().stream()
                            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                                    || "ROLE_SUPPORT".equals(a.getAuthority()));
                    if (!privileged && !order.isOwnedBy(jwt.getSubject())) {
                        throw new AccessDeniedException("Order belongs to another customer");
                    }
                    return ResponseEntity.ok(OrderSummaryResponse.from(order));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record OrderSummaryResponse(
            String orderId,
            String customerId,
            BigDecimal totalAmount,
            String currency,
            String status) {

        public static OrderSummaryResponse from(OrderAggregate order) {
            return new OrderSummaryResponse(
                    order.getOrderId(),
                    order.getCustomerId(),
                    order.getTotalAmount(),
                    order.getCurrency(),
                    order.getStatus().name());
        }
    }
}
