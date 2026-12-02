package com.ecommerce.gateway.routing.infrastructure;

import com.ecommerce.common.observability.CorrelationConstants;
import com.ecommerce.common.observability.ProblemDetailFactory;
import com.ecommerce.gateway.shared.configuration.GatewayRequestLimitsProperties;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

/**
 * Rejects oversized edge payloads with RFC 9457 {@code 413 Content Too Large}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RequestSizeLimitWebFilter implements WebFilter {

    private final GatewayRequestLimitsProperties limitsProperties;
    private final ObjectMapper objectMapper;

    public RequestSizeLimitWebFilter(
            GatewayRequestLimitsProperties limitsProperties,
            ObjectMapper objectMapper) {
        this.limitsProperties = limitsProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long contentLength = exchange.getRequest().getHeaders().getContentLength();
        long maxBytes = limitsProperties.maxContentLengthBytes();
        if (contentLength > maxBytes) {
            return writePayloadTooLarge(exchange, contentLength, maxBytes);
        }
        return chain.filter(exchange);
    }

    private Mono<Void> writePayloadTooLarge(ServerWebExchange exchange, long contentLength, long maxBytes) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.CONTENT_TOO_LARGE);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);

        ProblemDetail problem = ProblemDetailFactory.create(
                HttpStatus.CONTENT_TOO_LARGE,
                "PAYLOAD_TOO_LARGE",
                "Payload Too Large",
                "Request Content-Length (" + contentLength + " bytes) exceeds maximum allowed (" + maxBytes + " bytes).");
        problem.setInstance(exchange.getRequest().getURI());
        String correlationId = exchange.getRequest().getHeaders().getFirst(CorrelationConstants.HEADER_CORRELATION_ID);
        if (correlationId != null && !correlationId.isBlank()) {
            problem.setProperty("correlationId", correlationId);
        }

        byte[] payload = objectMapper.writeValueAsString(problem).getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(payload);
        return response.writeWith(Mono.just(buffer));
    }
}
