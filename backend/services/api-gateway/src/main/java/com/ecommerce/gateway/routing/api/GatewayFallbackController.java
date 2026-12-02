package com.ecommerce.gateway.routing.api;

import com.ecommerce.common.observability.ProblemDetailFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Circuit-breaker fallback endpoint returning RFC 9457 {@code 503 Service Unavailable}.
 */
@RestController
@RequestMapping("/fallback")
public class GatewayFallbackController {

    @RequestMapping("/{serviceName}")
    public Mono<ResponseEntity<ProblemDetail>> fallback(@PathVariable String serviceName) {
        ProblemDetail problem = ProblemDetailFactory.create(
                HttpStatus.SERVICE_UNAVAILABLE,
                "UPSTREAM_UNAVAILABLE",
                "Service Temporarily Unavailable",
                "Upstream service '" + serviceName + "' is currently unavailable. Please retry shortly.");
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem));
    }
}
