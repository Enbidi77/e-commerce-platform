package com.ecommerce.gateway.routing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.Test;

class GatewayRouteDefinitionTest {

    @Test
    void acceptsValidPublicRouteDefinition() {
        GatewayRouteDefinition route = new GatewayRouteDefinition(
                "order-service",
                "/api/v1/orders/**",
                URI.create("http://localhost:8087"),
                50,
                100);

        assertThat(route.routeId()).isEqualTo("order-service");
        assertThat(route.burstCapacity()).isGreaterThanOrEqualTo(route.replenishRatePerSecond());
    }

    @Test
    void rejectsExposingInternalRoutesThroughGateway() {
        assertThatThrownBy(() -> new GatewayRouteDefinition(
                "internal-inventory",
                "/internal/v1/reservations/**",
                URI.create("http://localhost:8083"),
                50,
                100))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Internal service routes");
    }

    @Test
    void rejectsBurstCapacitySmallerThanReplenishRate() {
        assertThatThrownBy(() -> new GatewayRouteDefinition(
                "catalog-service",
                "/api/v1/products/**",
                URI.create("http://localhost:8082"),
                100,
                50))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("burstCapacity");
    }
}
