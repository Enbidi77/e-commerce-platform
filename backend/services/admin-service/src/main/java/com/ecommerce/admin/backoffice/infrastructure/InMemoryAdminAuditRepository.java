package com.ecommerce.admin.backoffice.infrastructure;

import com.ecommerce.admin.backoffice.domain.AdminAuditEntry;
import com.ecommerce.admin.backoffice.domain.AdminAuditRepository;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory audit adapter; replaced by PostgreSQL/JPA in Phase 4.
 */
@Repository
public class InMemoryAdminAuditRepository implements AdminAuditRepository {

    private final List<AdminAuditEntry> entries = new CopyOnWriteArrayList<>();

    @Override
    public List<AdminAuditEntry> findRecent() {
        return List.copyOf(entries);
    }

    @Override
    public AdminAuditEntry save(AdminAuditEntry entry) {
        entries.add(entry);
        return entry;
    }
}
