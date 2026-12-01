package com.ecommerce.notification.dispatch.api;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal operational status endpoint for notification-service.
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationStatusController {

    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('SUPPORT', 'ADMIN')")
    public NotificationHealthSummary status() {
        return new NotificationHealthSummary("notification-service", "ASYNC_EVENT_READY");
    }

    public record NotificationHealthSummary(String service, String mode) {
    }
}
