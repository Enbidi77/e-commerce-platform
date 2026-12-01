package com.ecommerce.admin.backoffice.domain;

import java.util.List;

/**
 * Domain repository port for backoffice audit logs.
 */
public interface AdminAuditRepository {

    List<AdminAuditEntry> findRecent();

    AdminAuditEntry save(AdminAuditEntry entry);
}
