package com.ecommerce.common.security.reactive;

import com.ecommerce.common.security.KeycloakJwtGrantedAuthoritiesConverter;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.publisher.Mono;

/**
 * Reactive JWT converter for WebFlux Gateway converting Keycloak claims and OAuth2 scopes
 * into {@link JwtAuthenticationToken}.
 */
public class ReactiveKeycloakJwtAuthenticationConverter
        implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {

    private final KeycloakJwtGrantedAuthoritiesConverter authoritiesConverter;

    public ReactiveKeycloakJwtAuthenticationConverter(
            KeycloakJwtGrantedAuthoritiesConverter authoritiesConverter) {
        this.authoritiesConverter = authoritiesConverter;
    }

    @Override
    public Mono<AbstractAuthenticationToken> convert(Jwt jwt) {
        return Mono.just(new JwtAuthenticationToken(
                jwt,
                authoritiesConverter.convert(jwt),
                jwt.getSubject()));
    }
}
