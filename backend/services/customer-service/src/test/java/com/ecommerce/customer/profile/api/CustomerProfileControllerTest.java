package com.ecommerce.customer.profile.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.common.security.test.TestJwtFactory;
import com.ecommerce.customer.profile.application.CustomerProfileService;
import com.ecommerce.customer.profile.domain.CustomerProfile;
import com.ecommerce.customer.shared.configuration.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerProfileController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class CustomerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerProfileService profileService;

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsAuthenticatedCustomerProfileForCustomerJwt() throws Exception {
        when(profileService.getOrInitializeProfile(anyString(), anyString(), anyString()))
                .thenReturn(new CustomerProfile("cust-sub-1", "sub-1", "sub-1@example.test", "sub-1"));

        mockMvc.perform(get("/api/v1/customers/me")
                        .with(TestJwtFactory.customerRequest("sub-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("cust-sub-1"))
                .andExpect(jsonPath("$.keycloakSubject").value("sub-1"));
    }
}
