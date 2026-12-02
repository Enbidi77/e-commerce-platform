package com.ecommerce.gateway.routing.application;

import com.ecommerce.gateway.routing.domain.GatewayRouteDefinition;
import java.net.URI;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Provides baseline route catalog metadata across all 13 downstream services.
 */
@Service
public class GatewayMetadataService {

    private static final List<GatewayRouteDefinition> BASELINE_ROUTES = List.of(
            new GatewayRouteDefinition("customer-service", "/api/v1/customers/**", URI.create("http://localhost:8081"), 50, 100),
            new GatewayRouteDefinition("catalog-service", "/api/v1/products/**", URI.create("http://localhost:8082"), 200, 400),
            new GatewayRouteDefinition("inventory-service", "/api/v1/inventory/**", URI.create("http://localhost:8083"), 100, 200),
            new GatewayRouteDefinition("cart-service", "/api/v1/carts/**", URI.create("http://localhost:8084"), 150, 300),
            new GatewayRouteDefinition("pricing-service", "/api/v1/pricing/**", URI.create("http://localhost:8085"), 100, 200),
            new GatewayRouteDefinition("promotion-service", "/api/v1/promotions/**", URI.create("http://localhost:8086"), 100, 200),
            new GatewayRouteDefinition("order-service", "/api/v1/orders/**", URI.create("http://localhost:8087"), 50, 100),
            new GatewayRouteDefinition("payment-service", "/api/v1/payments/**", URI.create("http://localhost:8089"), 50, 100),
            new GatewayRouteDefinition("shipping-service", "/api/v1/shipments/**", URI.create("http://localhost:8090"), 50, 100),
            new GatewayRouteDefinition("notification-service", "/api/v1/notifications/**", URI.create("http://localhost:8091"), 30, 60),
            new GatewayRouteDefinition("review-service", "/api/v1/reviews/**", URI.create("http://localhost:8092"), 100, 200),
            new GatewayRouteDefinition("search-service", "/api/v1/search/**", URI.create("http://localhost:8093"), 200, 400),
            new GatewayRouteDefinition("admin-service", "/api/v1/admin/**", URI.create("http://localhost:8094"), 30, 60));

    public List<GatewayRouteDefinition> listBaselineRoutes() {
        return BASELINE_ROUTES;
    }
}
