package com.ecommerce.common.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * Pure interface contract for consumer-side idempotency tracking records.
 */
public interface InboxProcessedContract {

    UUID getEventId();

    String getConsumerGroup();

    Instant getProcessedAt();
}
