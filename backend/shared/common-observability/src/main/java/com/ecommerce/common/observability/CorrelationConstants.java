package com.ecommerce.common.observability;

/**
 * Shared HTTP header and SLF4J MDC keys used across platform services.
 */
public final class CorrelationConstants {

    public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
    public static final String HEADER_CAUSATION_ID = "X-Causation-Id";

    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_CAUSATION_ID = "causationId";
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_SPAN_ID = "spanId";

    private CorrelationConstants() {
    }
}
