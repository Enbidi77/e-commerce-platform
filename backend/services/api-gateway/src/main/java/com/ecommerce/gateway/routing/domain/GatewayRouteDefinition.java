package com.ecommerce.gateway.routing.domain;

import java.net.URI;
import java.util.Objects;

/**
 * Immutable route metadata and rate-limit baseline policy for edge ingress.
 */
public record GatewayRouteDefinition(
        String routeId,
        String pathPattern,
        URI targetUri,
        int replenishRatePerSecond,
        int burstCapacity) {

    public GatewayRouteDefinition {
        if (routeId == null || routeId.isBlank()) {
            throw new IllegalArgumentException("routeId must not be blank");
        }
        if (pathPattern == null || !pathPattern.startsWith("/")) {
            throw new IllegalArgumentException("pathPattern must start with '/'");
        }
        if (pathPattern.startsWith("/internal/")) {
            throw new IllegalArgumentException("Internal service routes must never be exposed on api-gateway");
        }
        Objects.requireNonNull(targetUri, "targetUri must not be null");
        if (replenishRatePerSecond <= 0) {
            throw new IllegalArgumentException("replenishRatePerSecond must be positive");
        }
        if (burstCapacity < replenishRatePerSecond) {
            throw new IllegalArgumentException("burstCapacity must be >= replenishRatePerSecond");
        }
    }
}
