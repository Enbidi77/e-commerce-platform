package com.ecommerce.common.observability;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.opentelemetry.api.trace.SpanContext;
import java.util.Optional;

/**
 * Lightweight, non-domain helpers for reading active trace/span identifiers and
 * attaching standard observability attributes.
 */
public final class TracingHelpers {

    private TracingHelpers() {
    }

    public static Optional<String> currentTraceId(Tracer tracer) {
        if (tracer == null) {
            return Optional.empty();
        }
        Span current = tracer.currentSpan();
        return current != null ? Optional.ofNullable(current.context().traceId()) : Optional.empty();
    }

    public static Optional<String> currentOtelTraceId() {
        SpanContext context = io.opentelemetry.api.trace.Span.current().getSpanContext();
        return context.isValid() ? Optional.of(context.getTraceId()) : Optional.empty();
    }
}
