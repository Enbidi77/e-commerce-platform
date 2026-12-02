package com.ecommerce.common.security;

/**
 * Spring Security authority and Keycloak JWT claim constants.
 */
public final class PlatformAuthorities {

    public static final String ROLE_PREFIX = "ROLE_";
    public static final String SCOPE_PREFIX = "SCOPE_";

    public static final String ROLE_CUSTOMER = "ROLE_CUSTOMER";
    public static final String ROLE_SELLER = "ROLE_SELLER";
    public static final String ROLE_SUPPORT = "ROLE_SUPPORT";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    public static final String CLAIM_REALM_ACCESS = "realm_access";
    public static final String CLAIM_RESOURCE_ACCESS = "resource_access";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_SCOPE = "scope";
    public static final String CLAIM_SCP = "scp";

    private PlatformAuthorities() {
    }
}
