package com.ecommerce.order.checkout.infrastructure;

import com.ecommerce.order.checkout.domain.OrderAggregate;
import com.ecommerce.order.checkout.domain.OrderRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory order adapter; replaced by PostgreSQL/JPA + transactional outbox in Phase 3.
 */
@Repository
public class InMemoryOrderRepository implements OrderRepository {

    private final Map<String, OrderAggregate> store = new ConcurrentHashMap<>();

    @Override
    public Optional<OrderAggregate> findByOrderId(String orderId) {
        return Optional.ofNullable(store.get(orderId));
    }

    @Override
    public OrderAggregate save(OrderAggregate order) {
        store.put(order.getOrderId(), order);
        return order;
    }
}
