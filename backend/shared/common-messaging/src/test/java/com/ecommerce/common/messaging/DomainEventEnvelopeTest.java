package com.ecommerce.common.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class DomainEventEnvelopeTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    record SamplePayload(String orderNumber, String status) {
    }

    @Test
    void factoryPopulatesEventIdAndTimestampAndSerializesCleanly() {
        DomainEventEnvelope<SamplePayload> envelope = DomainEventEnvelope.of(
                "OrderPlaced",
                1,
                "order-service",
                "corr-100",
                "cause-99",
                "ord-42",
                new SamplePayload("ORD-42", "PLACED"));

        assertThat(envelope.eventId()).isNotNull();
        assertThat(envelope.occurredAt()).isNotNull();
        assertThat(envelope.eventVersion()).isEqualTo(1);

        String json = objectMapper.writeValueAsString(envelope);
        DomainEventEnvelope<SamplePayload> restored = objectMapper.readValue(
                json, new TypeReference<>() {
                });

        assertThat(restored).isEqualTo(envelope);
    }

    @Test
    void rejectsInvalidEventVersionOrBlankFields() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();

        assertThatThrownBy(() -> new DomainEventEnvelope<>(
                id, "OrderPlaced", 0, now, "order-service", "c1", null, "ord-1", "p"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventVersion");

        assertThatThrownBy(() -> new DomainEventEnvelope<>(
                id, " ", 1, now, "order-service", "c1", null, "ord-1", "p"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");

        assertThatThrownBy(() -> new DomainEventEnvelope<>(
                id, "OrderPlaced", 1, now, "order-service", "c1", null, "", "p"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("aggregateId");
    }

    @Test
    void derivesDeadLetterTopicName() {
        assertThat(EventTopics.dlqOf(EventTopics.ORDER_EVENTS))
                .isEqualTo("ecommerce.order.events.dlq");
        assertThatThrownBy(() -> EventTopics.dlqOf(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
