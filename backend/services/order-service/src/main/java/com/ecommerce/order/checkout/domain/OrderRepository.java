package com.ecommerce.order.checkout.domain;

import java.util.Optional;

/**
 * Domain repository port for order aggregates.
 */
public interface OrderRepository {

    Optional<OrderAggregate> findByOrderId(String orderId);

    OrderAggregate save(OrderAggregate order);
}
