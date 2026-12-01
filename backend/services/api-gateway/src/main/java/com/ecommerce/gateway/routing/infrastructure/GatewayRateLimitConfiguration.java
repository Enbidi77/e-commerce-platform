package com.ecommerce.gateway.routing.infrastructure;

import java.net.InetSocketAddress;
import java.util.Optional;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

/**
 * Edge rate-limiting key resolver placeholder resolving authenticated subject or client IP.
 */
@Configuration
public class GatewayRateLimitConfiguration {

    @Bean
    public KeyResolver clientIpOrPrincipalKeyResolver() {
        return exchange -> exchange.getPrincipal()
                .map(principal -> "user:" + principal.getName())
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
                    if (forwarded != null && !forwarded.isBlank()) {
                        return "ip:" + forwarded.split(",")[0].trim();
                    }
                    return "ip:" + Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                            .map(InetSocketAddress::getHostString)
                            .orElse("unknown");
                }));
    }
}
