package com.ecommerce.payment.payment.api;

import com.ecommerce.payment.payment.application.PaymentApplicationService;
import com.ecommerce.payment.payment.domain.PaymentIntent;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Payment REST API baseline for payment intent lookup.
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentApplicationService paymentService;

    public PaymentController(PaymentApplicationService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{paymentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SUPPORT', 'ADMIN')")
    public ResponseEntity<PaymentSummaryResponse> getPayment(@PathVariable String paymentId) {
        return paymentService.findPayment(paymentId)
                .map(PaymentSummaryResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record PaymentSummaryResponse(
            String paymentId,
            String orderId,
            BigDecimal amount,
            BigDecimal refundedAmount,
            String currency,
            String status) {

        public static PaymentSummaryResponse from(PaymentIntent intent) {
            return new PaymentSummaryResponse(
                    intent.getPaymentId(),
                    intent.getOrderId(),
                    intent.getAmount(),
                    intent.getRefundedAmount(),
                    intent.getCurrency(),
                    intent.getStatus().name());
        }
    }
}
