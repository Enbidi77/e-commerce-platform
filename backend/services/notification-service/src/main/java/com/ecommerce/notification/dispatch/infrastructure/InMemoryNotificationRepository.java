package com.ecommerce.notification.dispatch.infrastructure;

import com.ecommerce.notification.dispatch.domain.NotificationRecord;
import com.ecommerce.notification.dispatch.domain.NotificationRepository;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory notification adapter; replaced by PostgreSQL/JPA + processed_events in Phase 4.
 */
@Repository
public class InMemoryNotificationRepository implements NotificationRepository {

    private final Map<String, NotificationRecord> store = new ConcurrentHashMap<>();
    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();

    @Override
    public boolean existsBySourceEventId(String sourceEventId) {
        return processedEventIds.contains(sourceEventId);
    }

    @Override
    public Optional<NotificationRecord> findByNotificationId(String notificationId) {
        return Optional.ofNullable(store.get(notificationId));
    }

    @Override
    public NotificationRecord save(NotificationRecord record) {
        processedEventIds.add(record.sourceEventId());
        store.put(record.notificationId(), record);
        return record;
    }
}
