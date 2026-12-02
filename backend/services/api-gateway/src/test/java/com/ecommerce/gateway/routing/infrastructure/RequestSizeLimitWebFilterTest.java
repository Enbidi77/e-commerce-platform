package com.ecommerce.gateway.routing.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.common.observability.CorrelationConstants;
import com.ecommerce.gateway.shared.configuration.GatewayRequestLimitsProperties;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.ObjectMapper;

class RequestSizeLimitWebFilterTest {

    private final RequestSizeLimitWebFilter filter = new RequestSizeLimitWebFilter(
            new GatewayRequestLimitsProperties(1024L),
            new ObjectMapper());

    @Test
    void allowsRequestWithinConfiguredContentLengthLimit() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/orders")
                        .header(HttpHeaders.CONTENT_LENGTH, "512")
                        .build());
        AtomicBoolean invoked = new AtomicBoolean(false);
        WebFilterChain chain = ex -> {
            invoked.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        assertThat(invoked).isTrue();
    }

    @Test
    void rejectsOversizedPayloadWithRfc9457ProblemDetail() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/orders")
                        .header(HttpHeaders.CONTENT_LENGTH, "4096")
                        .header(CorrelationConstants.HEADER_CORRELATION_ID, "corr-size-test")
                        .build());
        AtomicBoolean invoked = new AtomicBoolean(false);
        WebFilterChain chain = ex -> {
            invoked.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(invoked).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
        assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        String body = exchange.getResponse().getBodyAsString().block();
        assertThat(body).contains("PAYLOAD_TOO_LARGE").contains("corr-size-test");
    }
}
