package com.ecommerce.common.observability;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

class MdcTaskDecoratorTest {

    private final MdcTaskDecorator decorator = new MdcTaskDecorator();

    @AfterEach
    void cleanup() {
        MDC.clear();
    }

    @Test
    void propagatesMdcToWorkerAndRestoresWorkerPreviousState() throws Exception {
        MDC.put(CorrelationConstants.MDC_CORRELATION_ID, "caller-corr-42");
        Runnable decorated = decorator.decorate(() ->
                assertThat(MDC.get(CorrelationConstants.MDC_CORRELATION_ID)).isEqualTo("caller-corr-42"));

        AtomicReference<String> afterWorkerValue = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            MDC.put(CorrelationConstants.MDC_CORRELATION_ID, "worker-prior");
            decorated.run();
            afterWorkerValue.set(MDC.get(CorrelationConstants.MDC_CORRELATION_ID));
            MDC.clear();
        });
        worker.start();
        worker.join();

        assertThat(afterWorkerValue.get()).isEqualTo("worker-prior");
    }
}
