package com.ecommerce.common.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Servlet filter that binds correlation and causation IDs into SLF4J MDC and echoes
 * {@code X-Correlation-Id} on every HTTP response.
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class CorrelationIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String previousCorrelationId = MDC.get(CorrelationConstants.MDC_CORRELATION_ID);
        String previousCausationId = MDC.get(CorrelationConstants.MDC_CAUSATION_ID);

        String correlationId = CorrelationIdGenerator.resolveOrGenerate(
                request.getHeader(CorrelationConstants.HEADER_CORRELATION_ID));
        String causationId = CorrelationIdGenerator.sanitizeOptional(
                request.getHeader(CorrelationConstants.HEADER_CAUSATION_ID));

        MDC.put(CorrelationConstants.MDC_CORRELATION_ID, correlationId);
        if (causationId != null) {
            MDC.put(CorrelationConstants.MDC_CAUSATION_ID, causationId);
        } else {
            MDC.remove(CorrelationConstants.MDC_CAUSATION_ID);
        }
        response.setHeader(CorrelationConstants.HEADER_CORRELATION_ID, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            restoreOrRemove(CorrelationConstants.MDC_CORRELATION_ID, previousCorrelationId);
            restoreOrRemove(CorrelationConstants.MDC_CAUSATION_ID, previousCausationId);
        }
    }

    private static void restoreOrRemove(String key, String previousValue) {
        if (previousValue == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, previousValue);
        }
    }
}
