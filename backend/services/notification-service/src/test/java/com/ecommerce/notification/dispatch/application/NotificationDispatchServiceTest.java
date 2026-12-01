package com.ecommerce.notification.dispatch.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.notification.dispatch.domain.NotificationRecord;
import com.ecommerce.notification.dispatch.infrastructure.InMemoryNotificationRepository;
import org.junit.jupiter.api.Test;

class NotificationDispatchServiceTest {

    @Test
    void deduplicatesNotificationsBySourceEventId() {
        NotificationDispatchService service = new NotificationDispatchService(new InMemoryNotificationRepository());
        NotificationRecord record = new NotificationRecord(
                "notif-1",
                "evt-order-confirmed-1",
                "cust-1",
                NotificationRecord.NotificationChannel.EMAIL,
                "order-confirmed");

        assertThat(service.recordIfNotProcessed(record)).isTrue();
        assertThat(service.recordIfNotProcessed(record)).isFalse();
    }

    @Test
    void rejectsMissingSourceEventIdForIdempotency() {
        assertThatThrownBy(() -> new NotificationRecord(
                "notif-2",
                " ",
                "cust-1",
                NotificationRecord.NotificationChannel.SMS,
                "shipment-created"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sourceEventId");
    }
}
