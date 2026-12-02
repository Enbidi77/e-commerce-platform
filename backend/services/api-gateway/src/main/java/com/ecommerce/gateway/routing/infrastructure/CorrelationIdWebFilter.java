package com.ecommerce.gateway.routing.infrastructure;

import com.ecommerce.common.observability.CorrelationConstants;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Ensures every incoming request carries a safe {@code X-Correlation-Id} header,
 * strips untrusted internal headers at the edge, and echoes the correlation ID on responses.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdWebFilter implements WebFilter {

    private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(CorrelationConstants.HEADER_CORRELATION_ID);
        String correlationId = isSafe(incoming) ? incoming : UUID.randomUUID().toString();

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.set(CorrelationConstants.HEADER_CORRELATION_ID, correlationId);
                    headers.remove("X-Internal-User-Id");
                    headers.remove("X-Internal-Roles");
                    headers.remove("X-Forwarded-User");
                })
                .build();

        exchange.getResponse().getHeaders().set(CorrelationConstants.HEADER_CORRELATION_ID, correlationId);
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private static boolean isSafe(String value) {
        return value != null && SAFE_CORRELATION_ID.matcher(value).matches();
    }
}
