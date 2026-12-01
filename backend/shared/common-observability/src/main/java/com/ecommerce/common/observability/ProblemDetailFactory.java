package com.ecommerce.common.observability;

import java.net.URI;
import java.time.Instant;
import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/**
 * Factory for RFC 9457 Problem Details payloads enriched with platform metadata
 * ({@code timestamp}, {@code errorCode}, and active {@code correlationId}).
 */
public final class ProblemDetailFactory {

    private ProblemDetailFactory() {
    }

    public static ProblemDetail create(
            HttpStatusCode status,
            String errorCode,
            String title,
            String detail) {
        return create(
                status,
                errorCode,
                URI.create("urn:ecommerce:problem:" + errorCode.toLowerCase()),
                title,
                detail);
    }

    public static ProblemDetail create(BusinessPlatformException exception) {
        return create(
                exception.getStatus(),
                exception.getErrorCode(),
                exception.getType(),
                exception.getTitle(),
                exception.getMessage());
    }

    public static ProblemDetail create(
            HttpStatusCode status,
            String errorCode,
            URI type,
            String title,
            String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(type);
        problem.setTitle(title);
        problem.setProperty("errorCode", errorCode);
        problem.setProperty("timestamp", Instant.now().toString());
        String correlationId = MDC.get(CorrelationConstants.MDC_CORRELATION_ID);
        if (correlationId != null && !correlationId.isBlank()) {
            problem.setProperty("correlationId", correlationId);
        }
        return problem;
    }
}
