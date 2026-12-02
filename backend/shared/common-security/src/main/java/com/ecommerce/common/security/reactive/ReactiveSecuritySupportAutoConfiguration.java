package com.ecommerce.common.security.reactive;

import com.ecommerce.common.security.KeycloakJwtGrantedAuthoritiesConverter;
import com.ecommerce.common.security.ProblemDetailObjectMappers;
import com.ecommerce.common.security.SecuritySupportAutoConfiguration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;

/**
 * Auto-configuration for Reactive (WebFlux) API Gateway providing Keycloak JWT conversion
 * and RFC 9457 {@code 401}/{@code 403} security handlers.
 */
@AutoConfiguration(after = SecuritySupportAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnClass(name = {"reactor.core.publisher.Mono", "org.springframework.web.server.ServerWebExchange"})
public class ReactiveSecuritySupportAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ReactiveKeycloakJwtAuthenticationConverter reactiveKeycloakJwtAuthenticationConverter(
            KeycloakJwtGrantedAuthoritiesConverter authoritiesConverter) {
        return new ReactiveKeycloakJwtAuthenticationConverter(authoritiesConverter);
    }

    @Bean
    @ConditionalOnMissingBean
    public ReactiveProblemDetailServerAuthenticationEntryPoint reactiveProblemDetailServerAuthenticationEntryPoint(
            ObjectProvider<ObjectMapper> objectMapperProvider) {
        return new ReactiveProblemDetailServerAuthenticationEntryPoint(
                ProblemDetailObjectMappers.resolveOrDefault(objectMapperProvider));
    }

    @Bean
    @ConditionalOnMissingBean
    public ReactiveProblemDetailServerAccessDeniedHandler reactiveProblemDetailServerAccessDeniedHandler(
            ObjectProvider<ObjectMapper> objectMapperProvider) {
        return new ReactiveProblemDetailServerAccessDeniedHandler(
                ProblemDetailObjectMappers.resolveOrDefault(objectMapperProvider));
    }
}
