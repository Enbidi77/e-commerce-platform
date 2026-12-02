package com.ecommerce.gateway.shared.configuration;

import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Explicit CORS policy for API Gateway forbidding wildcard origins when credentials are enabled.
 */
@ConfigurationProperties(prefix = "ecommerce.gateway.cors")
public record GatewayCorsProperties(
        List<String> allowedOrigins,
        List<String> allowedMethods,
        List<String> allowedHeaders,
        List<String> exposedHeaders,
        boolean allowCredentials,
        long maxAgeSeconds) {

    public GatewayCorsProperties {
        if (allowedOrigins == null || allowedOrigins.isEmpty()) {
            allowedOrigins = List.of("http://localhost:3000");
        } else {
            allowedOrigins = allowedOrigins.stream()
                    .filter(origin -> origin != null && !origin.isBlank())
                    .flatMap(origin -> Arrays.stream(origin.split(",")))
                    .map(String::trim)
                    .filter(origin -> !origin.isEmpty())
                    .toList();
        }
        if (allowedOrigins.isEmpty()) {
            allowedOrigins = List.of("http://localhost:3000");
        }
        if (allowCredentials && allowedOrigins.stream().anyMatch(origin -> "*".equals(origin))) {
            throw new IllegalArgumentException("Wildcard '*' or blank CORS origin is forbidden when allowCredentials=true");
        }
        if (allowedMethods == null || allowedMethods.isEmpty()) {
            allowedMethods = List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
        }
        if (allowedHeaders == null || allowedHeaders.isEmpty()) {
            allowedHeaders = List.of("Authorization", "Content-Type", "X-Correlation-Id", "Idempotency-Key");
        }
        if (exposedHeaders == null || exposedHeaders.isEmpty()) {
            exposedHeaders = List.of("X-Correlation-Id");
        }
        if (maxAgeSeconds <= 0) {
            maxAgeSeconds = 3600L;
        }
    }
}
