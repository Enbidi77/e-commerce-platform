package com.ecommerce.admin.backoffice.application;

import com.ecommerce.admin.backoffice.domain.AdminAuditEntry;
import com.ecommerce.admin.backoffice.domain.AdminAuditRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Application service for backoffice audit logging and operational overview.
 */
@Service
public class AdminAuditService {

    private final AdminAuditRepository repository;

    public AdminAuditService(AdminAuditRepository repository) {
        this.repository = repository;
    }

    public List<AdminAuditEntry> listRecentEntries() {
        return repository.findRecent();
    }
}
