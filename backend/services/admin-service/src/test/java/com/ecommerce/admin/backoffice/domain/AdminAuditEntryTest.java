package com.ecommerce.admin.backoffice.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class AdminAuditEntryTest {

    @Test
    void acceptsAdminAndSupportActors() {
        AdminAuditEntry entry = new AdminAuditEntry(
                "aud-1",
                "admin-user",
                "ADMIN",
                "REFUND_OVERRIDE",
                "payment:pay-1",
                Instant.now());

        assertThat(entry.actorRole()).isEqualTo("ADMIN");
    }

    @Test
    void rejectsNonBackofficeRoles() {
        assertThatThrownBy(() -> new AdminAuditEntry(
                "aud-2",
                "cust-1",
                "CUSTOMER",
                "REFUND_OVERRIDE",
                "payment:pay-1",
                Instant.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ADMIN or SUPPORT");
    }
}
