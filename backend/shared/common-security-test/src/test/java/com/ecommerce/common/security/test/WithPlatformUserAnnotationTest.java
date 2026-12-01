package com.ecommerce.common.security.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
class WithPlatformUserAnnotationTest {

    @Test
    @WithMockCustomer
    void setsCustomerJwtAuthenticationContext() {
        assertRole("customer-test-1", "ROLE_CUSTOMER");
    }

    @Test
    @WithMockSeller
    void setsSellerJwtAuthenticationContext() {
        assertRole("seller-test-1", "ROLE_SELLER");
    }

    @Test
    @WithMockSupport
    void setsSupportJwtAuthenticationContext() {
        assertRole("support-test-1", "ROLE_SUPPORT");
    }

    @Test
    @WithMockAdmin
    void setsAdminJwtAuthenticationContext() {
        assertRole("admin-test-1", "ROLE_ADMIN");
    }

    @Test
    @WithPlatformUser(subject = "multi-user", roles = {PlatformRole.CUSTOMER, PlatformRole.SELLER})
    void setsCustomSubjectAndMultipleRoles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isInstanceOf(JwtAuthenticationToken.class);
        assertThat(auth.getName()).isEqualTo("multi-user");
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_CUSTOMER", "ROLE_SELLER");
    }

    private static void assertRole(String expectedSubject, String expectedAuthority) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isInstanceOf(JwtAuthenticationToken.class);
        assertThat(auth.getName()).isEqualTo(expectedSubject);
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly(expectedAuthority);
    }
}
