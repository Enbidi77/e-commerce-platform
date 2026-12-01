package com.ecommerce.common.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * Pure interface contract for service-local outbox records (each service owns its own JPA entity and table).
 */
public interface OutboxMessageContract {

    UUID getId();

    String getAggregateType();

    String getAggregateId();

    String getEventType();

    int getEventVersion();

    String getTopic();

    String getPayloadJson();

    String getCorrelationId();

    OutboxStatus getStatus();

    int getRetryCount();

    Instant getCreatedAt();

    Instant getPublishedAt();
}
