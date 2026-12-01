package com.ecommerce.admin.backoffice.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable audit trail entry enforcing authorized backoffice roles.
 */
public record AdminAuditEntry(
        String auditId,
        String actorSubject,
        String actorRole,
        String actionType,
        String targetResource,
        Instant occurredAt) {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "SUPPORT");

    public AdminAuditEntry {
        if (auditId == null || auditId.isBlank()) {
            throw new IllegalArgumentException("auditId must not be blank");
        }
        if (actorSubject == null || actorSubject.isBlank()) {
            throw new IllegalArgumentException("actorSubject must not be blank");
        }
        if (actorRole == null || !ALLOWED_ROLES.contains(actorRole)) {
            throw new IllegalArgumentException("actorRole must be ADMIN or SUPPORT");
        }
        if (actionType == null || actionType.isBlank()) {
            throw new IllegalArgumentException("actionType must not be blank");
        }
        if (targetResource == null || targetResource.isBlank()) {
            throw new IllegalArgumentException("targetResource must not be blank");
        }
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
