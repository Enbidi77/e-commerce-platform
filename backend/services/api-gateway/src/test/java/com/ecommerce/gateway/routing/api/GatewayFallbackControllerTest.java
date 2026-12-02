package com.ecommerce.gateway.routing.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import reactor.test.StepVerifier;

class GatewayFallbackControllerTest {

    private final GatewayFallbackController controller = new GatewayFallbackController();

    @Test
    void returnsRfc9457ServiceUnavailableForCircuitBreakerFallback() {
        StepVerifier.create(controller.fallback("order-service"))
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
                    ProblemDetail body = response.getBody();
                    assertThat(body).isNotNull();
                    assertThat(body.getProperties()).containsEntry("errorCode", "UPSTREAM_UNAVAILABLE");
                    assertThat(body.getDetail()).contains("order-service");
                })
                .verifyComplete();
    }
}
