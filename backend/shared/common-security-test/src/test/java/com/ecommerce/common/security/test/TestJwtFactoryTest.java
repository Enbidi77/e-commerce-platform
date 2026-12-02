package com.ecommerce.common.security.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class TestJwtFactoryTest {

    @Test
    void buildsKeycloakStructuredJwtAndAuthenticationTokenForAllRoles() {
        Jwt jwt = TestJwtFactory.jwt("user-42", PlatformRole.CUSTOMER, PlatformRole.SELLER);

        assertThat(jwt.getSubject()).isEqualTo("user-42");
        assertThat(jwt.getIssuer().toString()).isEqualTo(TestJwtFactory.DEFAULT_ISSUER);
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        assertThat(realmAccess).containsKey("roles");
        assertThat((List<?>) realmAccess.get("roles"))
                .map(Object::toString)
                .containsExactly("CUSTOMER", "SELLER");

        JwtAuthenticationToken token = TestJwtFactory.authenticationToken(
                "admin-1", PlatformRole.SUPPORT, PlatformRole.ADMIN);
        assertThat(token.getName()).isEqualTo("admin-1");
        assertThat(token.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_SUPPORT", "ROLE_ADMIN");
    }

    @Test
    void buildsMockMvcJwtRequestPostProcessors() throws Exception {
        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new EchoController())
                .build();

        JwtRequestPostProcessor customer = TestJwtFactory.customerRequest("cust-99");
        assertThat(customer).isNotNull();
        assertThat(TestJwtFactory.sellerRequest("sell-1")).isNotNull();
        assertThat(TestJwtFactory.supportRequest("supp-1")).isNotNull();
        assertThat(TestJwtFactory.adminRequest("adm-1")).isNotNull();

        mockMvc.perform(get("/test/me").with(customer))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));

        Jwt serviceJwt = TestJwtFactory.serviceClientJwt("ecommerce-service-client", "inventory.reserve", "orders.read");
        assertThat(serviceJwt.getClaimAsString("client_id")).isEqualTo("ecommerce-service-client");
        assertThat(serviceJwt.getClaimAsString("scope")).isEqualTo("inventory.reserve orders.read");
        assertThat(TestJwtFactory.serviceClientRequest("ecommerce-service-client", "inventory.reserve")).isNotNull();
    }

    @RestController
    static class EchoController {
        @GetMapping("/test/me")
        String me() {
            return "ok";
        }
    }
}
