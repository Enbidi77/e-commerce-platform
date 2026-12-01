package com.ecommerce.payment.payment.domain;

import java.util.Optional;

/**
 * Domain repository port for payment intents and transaction status lookups.
 */
public interface PaymentIntentRepository {

    Optional<PaymentIntent> findByPaymentId(String paymentId);

    PaymentIntent save(PaymentIntent intent);
}
