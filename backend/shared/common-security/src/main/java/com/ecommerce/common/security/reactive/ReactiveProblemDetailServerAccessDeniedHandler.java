package com.ecommerce.common.security.reactive;

import com.ecommerce.common.security.reactive.ReactiveProblemDetailServerAuthenticationEntryPoint.ReactiveSecurityProblemWriter;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

/**
 * Reactive {@link ServerAccessDeniedHandler} returning RFC 9457 {@link ProblemDetail}
 * JSON for {@code 403 Forbidden} responses at the API Gateway.
 */
public class ReactiveProblemDetailServerAccessDeniedHandler implements ServerAccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public ReactiveProblemDetailServerAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, AccessDeniedException denied) {
        return ReactiveSecurityProblemWriter.writeProblem(
                exchange,
                objectMapper,
                HttpStatus.FORBIDDEN,
                "FORBIDDEN",
                "Access Denied",
                "You do not have permission to access this resource");
    }
}
