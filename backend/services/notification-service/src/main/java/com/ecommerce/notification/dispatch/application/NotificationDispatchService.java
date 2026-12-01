package com.ecommerce.notification.dispatch.application;

import com.ecommerce.notification.dispatch.domain.NotificationRecord;
import com.ecommerce.notification.dispatch.domain.NotificationRepository;
import org.springframework.stereotype.Service;

/**
 * Application service for idempotent notification dispatch.
 */
@Service
public class NotificationDispatchService {

    private final NotificationRepository repository;

    public NotificationDispatchService(NotificationRepository repository) {
        this.repository = repository;
    }

    public boolean recordIfNotProcessed(NotificationRecord record) {
        if (repository.existsBySourceEventId(record.sourceEventId())) {
            return false;
        }
        repository.save(record);
        return true;
    }
}
