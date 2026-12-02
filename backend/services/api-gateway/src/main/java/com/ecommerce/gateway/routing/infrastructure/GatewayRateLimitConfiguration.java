package com.ecommerce.gateway.routing.infrastructure;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.gateway.filter.ratelimit.AbstractRateLimiter;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.support.ConfigurationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import reactor.core.publisher.Mono;

/**
 * Edge rate-limiting key resolver and fallback rate limiter when Redis is disabled (e.g., {@code test} profile).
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

    @Bean
    @Profile("test")
    @ConditionalOnMissingBean(RateLimiter.class)
    public RateLimiter<RedisRateLimiter.Config> fallbackNoOpRateLimiter(ConfigurationService configurationService) {
        return new NoOpRedisConfigRateLimiter(configurationService);
    }

    private static final class NoOpRedisConfigRateLimiter extends AbstractRateLimiter<RedisRateLimiter.Config> {

        private NoOpRedisConfigRateLimiter(ConfigurationService configurationService) {
            super(RedisRateLimiter.Config.class, RedisRateLimiter.CONFIGURATION_PROPERTY_NAME, configurationService);
        }

        @Override
        public Mono<Response> isAllowed(String routeId, String id) {
            return Mono.just(new Response(true, Map.of()));
        }
    }
}
