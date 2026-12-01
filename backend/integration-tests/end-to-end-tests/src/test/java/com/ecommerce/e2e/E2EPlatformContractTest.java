package com.ecommerce.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.common.messaging.DomainEventEnvelope;
import com.ecommerce.common.messaging.EventTopics;
import com.ecommerce.common.observability.CorrelationConstants;
import com.ecommerce.common.observability.CorrelationIdGenerator;
import com.ecommerce.common.security.test.PlatformRole;
import com.ecommerce.common.security.test.TestJwtFactory;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Phase 1 cross-module harness test verifying shared observability, messaging,
 * and security-test contracts interoperate cleanly.
 */
class E2EPlatformContractTest {

    record OrderPlacedSample(String orderId, BigDecimal totalAmount, String currency) {
    }

    @Test
    void sharedContractsComposeForCheckoutSagaFlow() {
        String correlationId = CorrelationIdGenerator.resolveOrGenerate(null);
        Jwt customerJwt = TestJwtFactory.jwt("cust-e2e-1", PlatformRole.CUSTOMER);

        DomainEventEnvelope<OrderPlacedSample> envelope = DomainEventEnvelope.of(
                "OrderPlaced",
                1,
                "order-service",
                correlationId,
                null,
                "ord-e2e-1",
                new OrderPlacedSample("ord-e2e-1", new BigDecimal("149.99"), "USD"));

        assertThat(customerJwt.getSubject()).isEqualTo("cust-e2e-1");
        assertThat(CorrelationConstants.HEADER_CORRELATION_ID).isEqualTo("X-Correlation-Id");
        assertThat(envelope.correlationId()).isEqualTo(correlationId);
        assertThat(envelope.payload().totalAmount()).isEqualByComparingTo("149.99");
        assertThat(EventTopics.dlqOf(EventTopics.ORDER_EVENTS)).isEqualTo("ecommerce.order.events.dlq");
    }
}
