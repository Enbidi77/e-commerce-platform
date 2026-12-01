package com.ecommerce.common.messaging;

/**
 * Lifecycle state of a service-local transactional outbox record.
 */
public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED,
    DEAD_LETTERED
}
