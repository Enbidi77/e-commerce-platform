package com.ecommerce.common.observability;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

/**
 * Propagates SLF4J MDC diagnostic context across async task boundaries and restores
 * the worker thread's prior MDC state on completion.
 */
public class MdcTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        Map<String, String> callerContext = MDC.getCopyOfContextMap();
        return () -> {
            Map<String, String> previousWorkerContext = MDC.getCopyOfContextMap();
            try {
                if (callerContext == null) {
                    MDC.clear();
                } else {
                    MDC.setContextMap(callerContext);
                }
                runnable.run();
            } finally {
                if (previousWorkerContext == null) {
                    MDC.clear();
                } else {
                    MDC.setContextMap(previousWorkerContext);
                }
            }
        };
    }
}
