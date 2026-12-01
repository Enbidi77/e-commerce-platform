package com.ecommerce.order.checkout.application;

import com.ecommerce.order.checkout.domain.OrderAggregate;
import com.ecommerce.order.checkout.domain.OrderRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Application service for checkout order lookups and Saga orchestration hooks.
 */
@Service
public class OrderCheckoutService {

    private final OrderRepository orderRepository;

    public OrderCheckoutService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public Optional<OrderAggregate> findOrder(String orderId) {
        return orderRepository.findByOrderId(orderId);
    }
}
