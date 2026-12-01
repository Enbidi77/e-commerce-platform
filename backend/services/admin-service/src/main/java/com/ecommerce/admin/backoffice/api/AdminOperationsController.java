package com.ecommerce.admin.backoffice.api;

import com.ecommerce.admin.backoffice.application.AdminAuditService;
import com.ecommerce.admin.backoffice.domain.AdminAuditEntry;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Backoffice REST API baseline restricted to ADMIN and SUPPORT roles.
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminOperationsController {

    private final AdminAuditService auditService;

    public AdminOperationsController(AdminAuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public AdminOverviewResponse overview() {
        List<AdminAuditEntry> recent = auditService.listRecentEntries();
        return new AdminOverviewResponse("admin-service", recent.size());
    }

    public record AdminOverviewResponse(String service, int auditEntryCount) {
    }
}
