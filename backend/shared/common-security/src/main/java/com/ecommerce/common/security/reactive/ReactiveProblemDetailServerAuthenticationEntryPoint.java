package com.ecommerce.common.security.reactive;

import com.ecommerce.common.observability.CorrelationConstants;
import com.ecommerce.common.observability.CorrelationIdGenerator;
import com.ecommerce.common.observability.ProblemDetailFactory;
import java.net.URI;
import org.slf4j.MDC;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

/**
 * Reactive {@link ServerAuthenticationEntryPoint} returning RFC 9457 {@link ProblemDetail}
 * JSON for {@code 401 Unauthorized} responses at the API Gateway.
 */
public class ReactiveProblemDetailServerAuthenticationEntryPoint implements ServerAuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public ReactiveProblemDetailServerAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException ex) {
        return ReactiveSecurityProblemWriter.writeProblem(
                exchange,
                objectMapper,
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication Required",
                "A valid bearer token is required to access this resource");
    }

    static final class ReactiveSecurityProblemWriter {

        private ReactiveSecurityProblemWriter() {
        }

        static Mono<Void> writeProblem(
                ServerWebExchange exchange,
                ObjectMapper objectMapper,
                HttpStatus status,
                String errorCode,
                String title,
                String detail) {
            String headerCorr = exchange.getRequest().getHeaders()
                    .getFirst(CorrelationConstants.HEADER_CORRELATION_ID);
            String correlationId = CorrelationIdGenerator.sanitizeOptional(headerCorr);
            String previous = MDC.get(CorrelationConstants.MDC_CORRELATION_ID);
            if (correlationId != null) {
                MDC.put(CorrelationConstants.MDC_CORRELATION_ID, correlationId);
            }
            ProblemDetail problem;
            try {
                problem = ProblemDetailFactory.create(status, errorCode, title, detail);
                URI requestUri = exchange.getRequest().getURI();
                if (requestUri.getPath() != null) {
                    problem.setInstance(URI.create(requestUri.getPath()));
                }
            } finally {
                if (previous == null) {
                    MDC.remove(CorrelationConstants.MDC_CORRELATION_ID);
                } else {
                    MDC.put(CorrelationConstants.MDC_CORRELATION_ID, previous);
                }
            }

            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(status);
            response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
            byte[] bytes = objectMapper.writeValueAsBytes(problem);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        }
    }
}
