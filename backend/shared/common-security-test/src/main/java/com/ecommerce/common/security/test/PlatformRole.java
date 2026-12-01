package com.ecommerce.common.security.test;

/**
 * Canonical platform RBAC roles backed by Keycloak realm roles.
 */
public enum PlatformRole {
    CUSTOMER,
    SELLER,
    SUPPORT,
    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
