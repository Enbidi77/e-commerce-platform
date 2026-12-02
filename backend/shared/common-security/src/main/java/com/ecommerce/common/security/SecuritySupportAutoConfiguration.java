package com.ecommerce.common.security;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Shared auto-configuration registering {@link SecurityProperties},
 * {@link KeycloakJwtGrantedAuthoritiesConverter}, and {@link JwtAudienceValidator}.
 */
@AutoConfiguration
@EnableConfigurationProperties(SecurityProperties.class)
public class SecuritySupportAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public KeycloakJwtGrantedAuthoritiesConverter keycloakJwtGrantedAuthoritiesConverter(
            SecurityProperties properties) {
        return new KeycloakJwtGrantedAuthoritiesConverter(properties.getJwt().getClientId());
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAudienceValidator jwtAudienceValidator(SecurityProperties properties) {
        return new JwtAudienceValidator(properties.getJwt().getExpectedAudience());
    }
}
