package com.ecommerce.payment.payment.application;

import com.ecommerce.payment.payment.domain.PaymentIntent;
import com.ecommerce.payment.payment.domain.PaymentIntentRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Application service for payment status and gateway command orchestration.
 */
@Service
public class PaymentApplicationService {

    private final PaymentIntentRepository repository;

    public PaymentApplicationService(PaymentIntentRepository repository) {
        this.repository = repository;
    }

    public Optional<PaymentIntent> findPayment(String paymentId) {
        return repository.findByPaymentId(paymentId);
    }
}
