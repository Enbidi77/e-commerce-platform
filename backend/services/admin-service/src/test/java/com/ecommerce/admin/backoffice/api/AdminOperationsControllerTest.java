package com.ecommerce.admin.backoffice.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.admin.backoffice.application.AdminAuditService;
import com.ecommerce.admin.shared.configuration.SecurityConfig;
import com.ecommerce.common.security.SecuritySupportAutoConfiguration;
import com.ecommerce.common.security.servlet.ServletSecuritySupportAutoConfiguration;
import com.ecommerce.common.security.test.TestJwtFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminOperationsController.class)
@Import(SecurityConfig.class)
@ImportAutoConfiguration({SecuritySupportAutoConfiguration.class, ServletSecuritySupportAutoConfiguration.class})
@ActiveProfiles("test")
class AdminOperationsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminAuditService auditService;

    @Test
    void rejectsUnauthenticatedAdminAccessWithRfc9457() throws Exception {
        mockMvc.perform(get("/api/v1/admin/overview"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void deniesCustomerRoleFromAdminOverviewWithRfc9457() throws Exception {
        mockMvc.perform(get("/api/v1/admin/overview")
                        .with(TestJwtFactory.customerRequest("cust-1")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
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
