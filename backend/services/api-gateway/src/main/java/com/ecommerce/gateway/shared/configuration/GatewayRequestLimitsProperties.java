package com.ecommerce.gateway.shared.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Edge request payload limit configuration.
 */
@ConfigurationProperties(prefix = "ecommerce.gateway.request-limits")
public record GatewayRequestLimitsProperties(long maxContentLengthBytes) {

    public static final long DEFAULT_MAX_BYTES = 2L * 1024L * 1024L;

    public GatewayRequestLimitsProperties {
        if (maxContentLengthBytes <= 0) {
            maxContentLengthBytes = DEFAULT_MAX_BYTES;
        }
    }
}
