package com.ecommerce.notification.dispatch.domain;

import java.util.Objects;

/**
 * Domain record baseline representing an idempotent customer notification dispatch tied to an {@code eventId}.
 */
public record NotificationRecord(
        String notificationId,
        String sourceEventId,
        String recipientId,
        NotificationChannel channel,
        String templateKey) {

    public NotificationRecord {
        if (notificationId == null || notificationId.isBlank()) {
            throw new IllegalArgumentException("notificationId must not be blank");
        }
        if (sourceEventId == null || sourceEventId.isBlank()) {
            throw new IllegalArgumentException("sourceEventId must not be blank for idempotency");
        }
        if (recipientId == null || recipientId.isBlank()) {
            throw new IllegalArgumentException("recipientId must not be blank");
        }
        Objects.requireNonNull(channel, "channel must not be null");
        if (templateKey == null || templateKey.isBlank()) {
            throw new IllegalArgumentException("templateKey must not be blank");
        }
    }

    public enum NotificationChannel {
        EMAIL,
        SMS,
        PUSH
    }
}
