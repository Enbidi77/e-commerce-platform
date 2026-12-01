package com.ecommerce.admin.backoffice.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.admin.backoffice.application.AdminAuditService;
import com.ecommerce.admin.shared.configuration.SecurityConfig;
import com.ecommerce.common.security.test.TestJwtFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminOperationsController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class AdminOperationsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminAuditService auditService;

    @Test
    void deniesCustomerRoleFromAdminOverview() throws Exception {
        mockMvc.perform(get("/api/v1/admin/overview")
                        .with(TestJwtFactory.customerRequest("cust-1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsAdminRoleToReadOverview() throws Exception {
        when(auditService.listRecentEntries()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/admin/overview")
                        .with(TestJwtFactory.adminRequest("admin-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("admin-service"));
    }
}
