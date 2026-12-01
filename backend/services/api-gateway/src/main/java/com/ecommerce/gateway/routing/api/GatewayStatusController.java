package com.ecommerce.gateway.routing.api;

import com.ecommerce.gateway.routing.application.GatewayMetadataService;
import com.ecommerce.gateway.routing.domain.GatewayRouteDefinition;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes baseline edge route catalog for authorized operators.
 */
@RestController
@RequestMapping("/api/v1/gateway")
public class GatewayStatusController {

    private final GatewayMetadataService metadataService;

    public GatewayStatusController(GatewayMetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/routes")
    @PreAuthorize("hasRole('ADMIN')")
    public List<RouteSummaryResponse> routes() {
        return metadataService.listBaselineRoutes().stream()
                .map(RouteSummaryResponse::from)
                .toList();
    }

    public record RouteSummaryResponse(
            String routeId,
            String pathPattern,
            String targetUri,
            int replenishRatePerSecond,
            int burstCapacity) {

        public static RouteSummaryResponse from(GatewayRouteDefinition definition) {
            return new RouteSummaryResponse(
                    definition.routeId(),
                    definition.pathPattern(),
                    definition.targetUri().toString(),
                    definition.replenishRatePerSecond(),
                    definition.burstCapacity());
        }
    }
}
