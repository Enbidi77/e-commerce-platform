package com.ecommerce.gateway;

import com.ecommerce.gateway.shared.configuration.GatewayCorsProperties;
import com.ecommerce.gateway.shared.configuration.GatewayRequestLimitsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({GatewayCorsProperties.class, GatewayRequestLimitsProperties.class})
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
