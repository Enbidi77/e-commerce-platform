package com.ecommerce.gateway.routing.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

import com.ecommerce.common.observability.CorrelationConstants;
import com.ecommerce.gateway.shared.configuration.GatewayCorsProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GatewaySecurityAndRoutingTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private RouteLocator routeLocator;

    @Autowired
    private GatewayCorsProperties corsProperties;

    @MockitoBean
    private ReactiveJwtDecoder reactiveJwtDecoder;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        this.webTestClient = WebTestClient.bindToApplicationContext(applicationContext)
                .apply(springSecurity())
                .configureClient()
                .baseUrl("http://localhost:8080")
                .build();
    }

    @Test
    void loadsRoutesForAllThirteenDownstreamServices() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block();

        assertThat(routeIds).containsExactlyInAnyOrder(
                "customer-service",
                "catalog-service",
                "inventory-service",
                "cart-service",
                "pricing-service",
                "promotion-service",
                "order-service",
                "payment-service",
                "shipping-service",
                "notification-service",
                "review-service",
                "search-service",
                "admin-service");
    }

    @Test
    void rejectsUnauthenticatedProtectedRouteAndPropagatesCorrelationId() {
        webTestClient.get()
                .uri("/api/v1/orders/ord-1")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().exists(CorrelationConstants.HEADER_CORRELATION_ID);
    }

    @Test
    void blocksInternalRoutesEvenForAdminRole() {
        webTestClient.mutateWith(mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .get()
                .uri("/internal/v1/inventory/reserve")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void restrictsAdminRoutesFromCustomerRoleAndAllowsAdminOnGatewayRoutes() {
        webTestClient.mutateWith(mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                .get()
                .uri("/api/v1/admin/overview")
                .exchange()
                .expectStatus().isForbidden();

        webTestClient.mutateWith(mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .get()
                .uri("/api/v1/gateway/routes")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(13);
    }

    @Test
    void enforcesExplicitCorsOrigins() {
        assertThat(corsProperties.allowedOrigins()).contains("http://localhost:3000", "http://127.0.0.1:3000");
        assertThat(corsProperties.allowedMethods()).contains("GET");
        webTestClient.options()
                .uri("/api/v1/products")
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000");

        webTestClient.options()
                .uri("/api/v1/products")
                .header(HttpHeaders.ORIGIN, "https://untrusted.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    @Test
    void rejectsOversizedPayloadAtEdgeWith413() {
        webTestClient.mutateWith(mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                .post()
                .uri("/api/v1/orders")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(3L * 1024L * 1024L))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
    }
}
