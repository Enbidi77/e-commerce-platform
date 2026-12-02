package com.ecommerce.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Platform security properties for JWT audience validation and Keycloak client role mapping.
 */
@ConfigurationProperties(prefix = "ecommerce.security")
public class SecurityProperties {

    private JwtProperties jwt = new JwtProperties();

    public JwtProperties getJwt() {
        return jwt;
    }

    public void setJwt(JwtProperties jwt) {
        this.jwt = jwt != null ? jwt : new JwtProperties();
    }

    public static class JwtProperties {

        private String expectedAudience;
        private String clientId;

        public String getExpectedAudience() {
            return expectedAudience;
        }

        public void setExpectedAudience(String expectedAudience) {
            this.expectedAudience = expectedAudience;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }
    }
}
