package com.ecommerce.gateway.shared.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class GatewayCorsPropertiesTest {

    @Test
    void acceptsExplicitOriginWithCredentials() {
        GatewayCorsProperties properties = new GatewayCorsProperties(
                List.of("http://localhost:3000"),
                List.of("GET", "POST"),
                List.of("Authorization"),
                List.of("X-Correlation-Id"),
                true,
                3600L);

        assertThat(properties.allowedOrigins()).containsExactly("http://localhost:3000");
        assertThat(properties.allowCredentials()).isTrue();
    }

    @Test
    void rejectsWildcardOriginWhenCredentialsEnabled() {
        assertThatThrownBy(() -> new GatewayCorsProperties(
                List.of("*"),
                List.of("GET"),
                List.of("Authorization"),
                List.of("X-Correlation-Id"),
                true,
                3600L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Wildcard '*'");
    }
}
