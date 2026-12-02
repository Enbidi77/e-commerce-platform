package com.ecommerce.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtAudienceValidatorTest {

    @Test
    void succeedsWhenExpectedAudienceIsBlankOrUnset() {
        JwtAudienceValidator validator = new JwtAudienceValidator("  ");
        Jwt jwt = sampleJwt(List.of("account"));

        assertThat(validator.validate(jwt).hasErrors()).isFalse();
    }

    @Test
    void validatesAudienceWhenConfigured() {
        JwtAudienceValidator validator = new JwtAudienceValidator("ecommerce-api");

        assertThat(validator.validate(sampleJwt(List.of("account", "ecommerce-api"))).hasErrors())
                .isFalse();

        OAuth2TokenValidatorResult failure = validator.validate(sampleJwt(List.of("other-aud")));
        assertThat(failure.hasErrors()).isTrue();
        assertThat(failure.getErrors())
                .anySatisfy(err -> assertThat(err.getDescription()).contains("ecommerce-api"));
    }

    @Test
    void combinesIssuerAndOptionalAudienceValidation() {
        OAuth2TokenValidator<Jwt> validator = PlatformJwtValidators.withIssuerAndOptionalAudience(
                "http://localhost:8088/realms/ecommerce",
                "ecommerce-api");

        Jwt valid = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("cust-1")
                .issuer("http://localhost:8088/realms/ecommerce")
                .audience(List.of("ecommerce-api"))
                .issuedAt(Instant.now().minusSeconds(5))
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        assertThat(validator.validate(valid).hasErrors()).isFalse();
    }

    private static Jwt sampleJwt(List<String> audiences) {
        return Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("cust-1")
                .audience(audiences)
                .build();
    }
}
