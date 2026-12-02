package com.ecommerce.common.security;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;

/**
 * Convenience builders combining standard issuer/timestamp JWT validators with optional
 * platform audience validation.
 */
public final class PlatformJwtValidators {

    private PlatformJwtValidators() {
    }

    public static OAuth2TokenValidator<Jwt> withIssuerAndOptionalAudience(
            String issuerUri,
            String expectedAudience) {
        OAuth2TokenValidator<Jwt> base = (issuerUri != null && !issuerUri.isBlank())
                ? JwtValidators.createDefaultWithIssuer(issuerUri)
                : JwtValidators.createDefault();
        if (expectedAudience == null || expectedAudience.isBlank()) {
            return base;
        }
        return new DelegatingOAuth2TokenValidator<>(base, new JwtAudienceValidator(expectedAudience));
    }
}
