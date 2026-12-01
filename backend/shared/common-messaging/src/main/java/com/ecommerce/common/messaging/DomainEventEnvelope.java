package com.ecommerce.common.messaging;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Versioned technical envelope wrapping domain event payloads across Kafka and transactional outbox boundaries.
 */
public record DomainEventEnvelope<T>(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String producer,
        String correlationId,
        String causationId,
        String aggregateId,
        T payload) {

    public DomainEventEnvelope {
        Objects.requireNonNull(eventId, "eventId must not be null");
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must not be blank");
        }
        if (eventVersion < 1) {
            throw new IllegalArgumentException("eventVersion must be >= 1");
        }
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        if (producer == null || producer.isBlank()) {
            throw new IllegalArgumentException("producer must not be blank");
        }
        if (aggregateId == null || aggregateId.isBlank()) {
            throw new IllegalArgumentException("aggregateId must not be blank");
        }
        Objects.requireNonNull(payload, "payload must not be null");
    }

    public static <T> DomainEventEnvelope<T> of(
            String eventType,
            int eventVersion,
            String producer,
            String correlationId,
            String causationId,
            String aggregateId,
            T payload) {
        return new DomainEventEnvelope<>(
                UUID.randomUUID(),
                eventType,
                eventVersion,
                Instant.now(),
                producer,
                correlationId,
                causationId,
                aggregateId,
                payload);
    }
}
