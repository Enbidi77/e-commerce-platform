package com.ecommerce.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.common.observability.CorrelationConstants;
import com.ecommerce.common.security.reactive.ReactiveKeycloakJwtAuthenticationConverter;
import com.ecommerce.common.security.reactive.ReactiveProblemDetailServerAccessDeniedHandler;
import com.ecommerce.common.security.reactive.ReactiveProblemDetailServerAuthenticationEntryPoint;
import com.ecommerce.common.security.servlet.KeycloakJwtAuthenticationConverter;
import com.ecommerce.common.security.servlet.ProblemDetailAccessDeniedHandler;
import com.ecommerce.common.security.servlet.ProblemDetailAuthenticationEntryPoint;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class ProblemDetailSecurityHandlersTest {

    private final ObjectMapper objectMapper = ProblemDetailObjectMappers.createDefault();

    @AfterEach
    void cleanup() {
        MDC.clear();
    }

    @Test
    void servletHandlersReturnRfc9457ProblemDetailWithCorrelationId() throws Exception {
        MDC.put(CorrelationConstants.MDC_CORRELATION_ID, "corr-sec-401");
        ProblemDetailAuthenticationEntryPoint entryPoint = new ProblemDetailAuthenticationEntryPoint(objectMapper);
        ProblemDetailAccessDeniedHandler deniedHandler = new ProblemDetailAccessDeniedHandler(objectMapper);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/users");
        MockHttpServletResponse unauthResponse = new MockHttpServletResponse();
        entryPoint.commence(request, unauthResponse, new BadCredentialsException("expired"));

        assertThat(unauthResponse.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(unauthResponse.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        JsonNode unauthJson = objectMapper.readTree(unauthResponse.getContentAsString());
        assertThat(unauthJson.get("status").asInt()).isEqualTo(401);
        assertThat(unauthJson.get("errorCode").asText()).isEqualTo("UNAUTHORIZED");
        assertThat(unauthJson.get("correlationId").asText()).isEqualTo("corr-sec-401");
        assertThat(unauthJson.get("instance").asText()).isEqualTo("/api/v1/admin/users");

        MockHttpServletResponse forbiddenResponse = new MockHttpServletResponse();
        deniedHandler.handle(request, forbiddenResponse, new AccessDeniedException("role required"));

        assertThat(forbiddenResponse.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        JsonNode forbiddenJson = objectMapper.readTree(forbiddenResponse.getContentAsString());
        assertThat(forbiddenJson.get("status").asInt()).isEqualTo(403);
        assertThat(forbiddenJson.get("errorCode").asText()).isEqualTo("FORBIDDEN");
    }

    @Test
    void reactiveHandlersAndConvertersProduceExpectedTokensAndProblemJson() {
        KeycloakJwtGrantedAuthoritiesConverter authoritiesConverter = new KeycloakJwtGrantedAuthoritiesConverter();
        KeycloakJwtAuthenticationConverter servletConverter = new KeycloakJwtAuthenticationConverter(authoritiesConverter);
        ReactiveKeycloakJwtAuthenticationConverter reactiveConverter =
                new ReactiveKeycloakJwtAuthenticationConverter(authoritiesConverter);

        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("admin-99")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("realm_access", Map.of("roles", List.of("ADMIN")))
                .build();

        AbstractAuthenticationToken servletAuth = servletConverter.convert(jwt);
        AbstractAuthenticationToken reactiveAuth = reactiveConverter.convert(jwt).block();

        assertThat(servletAuth).isNotNull();
        assertThat(reactiveAuth).isNotNull();
        assertThat(servletAuth.getName()).isEqualTo("admin-99");
        assertThat(reactiveAuth.getName()).isEqualTo("admin-99");
        assertThat(reactiveAuth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");

        ReactiveProblemDetailServerAuthenticationEntryPoint entryPoint =
                new ReactiveProblemDetailServerAuthenticationEntryPoint(objectMapper);
        ReactiveProblemDetailServerAccessDeniedHandler deniedHandler =
                new ReactiveProblemDetailServerAccessDeniedHandler(objectMapper);

        MockServerWebExchange unauthExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/orders")
                        .header(CorrelationConstants.HEADER_CORRELATION_ID, "corr-gw-1")
                        .build());
        entryPoint.commence(unauthExchange, new BadCredentialsException("missing")).block();

        assertThat(unauthExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(unauthExchange.getResponse().getHeaders().getContentType())
                .isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        String unauthBody = unauthExchange.getResponse().getBodyAsString().block();
        JsonNode unauthJson = objectMapper.readTree(unauthBody.getBytes(StandardCharsets.UTF_8));
        assertThat(unauthJson.get("errorCode").asText()).isEqualTo("UNAUTHORIZED");
        assertThat(unauthJson.get("correlationId").asText()).isEqualTo("corr-gw-1");

        MockServerWebExchange deniedExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/admin/audit").build());
        deniedHandler.handle(deniedExchange, new AccessDeniedException("forbidden")).block();

        assertThat(deniedExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        JsonNode deniedJson = objectMapper.readTree(deniedExchange.getResponse().getBodyAsString().block());
        assertThat(deniedJson.get("errorCode").asText()).isEqualTo("FORBIDDEN");
    }
}
