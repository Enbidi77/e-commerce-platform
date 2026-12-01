package com.ecommerce.gateway.routing.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.common.observability.CorrelationConstants;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class CorrelationIdWebFilterTest {

    private final CorrelationIdWebFilter filter = new CorrelationIdWebFilter();

    @Test
    void generatesCorrelationIdWhenAbsent() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/products").build());
        AtomicReference<String> forwarded = new AtomicReference<>();

        WebFilterChain chain = mutatedExchange -> {
            forwarded.set(mutatedExchange.getRequest().getHeaders()
                    .getFirst(CorrelationConstants.HEADER_CORRELATION_ID));
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(forwarded.get()).isNotBlank();
        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationConstants.HEADER_CORRELATION_ID))
                .isEqualTo(forwarded.get());
    }

    @Test
    void replacesUnsafeCorrelationIdToPreventHeaderInjection() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/orders")
                        .header(CorrelationConstants.HEADER_CORRELATION_ID, "bad\r\ninjected")
                        .build());
        AtomicReference<String> forwarded = new AtomicReference<>();

        WebFilterChain chain = mutatedExchange -> {
            forwarded.set(mutatedExchange.getRequest().getHeaders()
                    .getFirst(CorrelationConstants.HEADER_CORRELATION_ID));
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(forwarded.get()).isNotBlank().doesNotContain("\r", "\n");
    }
}
