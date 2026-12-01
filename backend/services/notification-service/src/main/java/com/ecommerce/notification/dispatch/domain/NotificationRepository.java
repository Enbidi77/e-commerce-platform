package com.ecommerce.notification.dispatch.domain;

import java.util.Optional;

/**
 * Domain repository port for notification delivery audit and event deduplication.
 */
public interface NotificationRepository {

    boolean existsBySourceEventId(String sourceEventId);

    Optional<NotificationRecord> findByNotificationId(String notificationId);

    NotificationRecord save(NotificationRecord record);
}
