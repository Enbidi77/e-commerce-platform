package com.ecommerce.common.messaging;

/**
 * Service-local transactional outbox port invoked inside the same database transaction as aggregate mutations.
 */
public interface OutboxPublisher {

    void enqueue(String aggregateType, DomainEventEnvelope<?> envelope, String topic);
}
