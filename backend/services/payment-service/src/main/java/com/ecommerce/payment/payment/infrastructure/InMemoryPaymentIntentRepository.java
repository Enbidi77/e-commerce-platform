package com.ecommerce.payment.payment.infrastructure;

import com.ecommerce.payment.payment.domain.PaymentIntent;
import com.ecommerce.payment.payment.domain.PaymentIntentRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory payment adapter; replaced by PostgreSQL/JPA + transactional outbox in Phase 3.
 */
@Repository
public class InMemoryPaymentIntentRepository implements PaymentIntentRepository {

    private final Map<String, PaymentIntent> store = new ConcurrentHashMap<>();

    @Override
    public Optional<PaymentIntent> findByPaymentId(String paymentId) {
        return Optional.ofNullable(store.get(paymentId));
    }

    @Override
    public PaymentIntent save(PaymentIntent intent) {
        store.put(intent.getPaymentId(), intent);
        return intent;
    }
}
