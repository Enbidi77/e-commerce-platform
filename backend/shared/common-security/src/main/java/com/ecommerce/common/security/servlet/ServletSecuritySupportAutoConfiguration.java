package com.ecommerce.common.security.servlet;

import com.ecommerce.common.security.KeycloakJwtGrantedAuthoritiesConverter;
import com.ecommerce.common.security.ProblemDetailObjectMappers;
import com.ecommerce.common.security.SecuritySupportAutoConfiguration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import tools.jackson.databind.ObjectMapper;

/**
 * Auto-configuration for Servlet-based microservices providing Keycloak JWT conversion
 * and RFC 9457 {@code 401}/{@code 403} security handlers.
 */
@AutoConfiguration(after = SecuritySupportAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(name = {"jakarta.servlet.Filter", "jakarta.servlet.http.HttpServletResponse"})
public class ServletSecuritySupportAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(JwtAuthenticationConverter.class)
    public KeycloakJwtAuthenticationConverter keycloakJwtAuthenticationConverter(
            KeycloakJwtGrantedAuthoritiesConverter authoritiesConverter) {
        return new KeycloakJwtAuthenticationConverter(authoritiesConverter);
    }

    @Bean
    @ConditionalOnMissingBean
    public ProblemDetailAuthenticationEntryPoint problemDetailAuthenticationEntryPoint(
            ObjectProvider<ObjectMapper> objectMapperProvider) {
        return new ProblemDetailAuthenticationEntryPoint(
                ProblemDetailObjectMappers.resolveOrDefault(objectMapperProvider));
    }

    @Bean
    @ConditionalOnMissingBean
    public ProblemDetailAccessDeniedHandler problemDetailAccessDeniedHandler(
            ObjectProvider<ObjectMapper> objectMapperProvider) {
        return new ProblemDetailAccessDeniedHandler(
                ProblemDetailObjectMappers.resolveOrDefault(objectMapperProvider));
    }
}
