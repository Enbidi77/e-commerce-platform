package com.ecommerce.common.observability;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class ProblemDetailFactoryTest {

    @AfterEach
    void cleanup() {
        MDC.clear();
    }

    @Test
    void buildsRfc9457ProblemDetailWithCorrelationIdAndErrorCode() {
        MDC.put(CorrelationConstants.MDC_CORRELATION_ID, "corr-test-001");
        BusinessPlatformException ex = new BusinessPlatformException(
                HttpStatus.CONFLICT,
                "INSUFFICIENT_STOCK",
                "Insufficient Stock",
                "Requested 5 units but only 2 available");

        ProblemDetail problem = ProblemDetailFactory.create(ex);

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getTitle()).isEqualTo("Insufficient Stock");
        assertThat(problem.getDetail()).isEqualTo("Requested 5 units but only 2 available");
        assertThat(problem.getType()).isEqualTo(URI.create("urn:ecommerce:problem:insufficient_stock"));
        assertThat(problem.getProperties())
                .containsEntry("errorCode", "INSUFFICIENT_STOCK")
                .containsEntry("correlationId", "corr-test-001")
                .containsKey("timestamp");
    }
}
