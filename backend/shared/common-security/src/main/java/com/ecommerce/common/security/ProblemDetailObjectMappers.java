package com.ecommerce.common.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Resolves the application's {@link ObjectMapper} or builds a fallback {@link JsonMapper}
 * with {@link ProblemDetailJacksonMixin} registered so RFC 9457 extension properties serialize flat.
 */
public final class ProblemDetailObjectMappers {

    private ProblemDetailObjectMappers() {
    }

    public static ObjectMapper resolveOrDefault(ObjectProvider<ObjectMapper> provider) {
        return provider.getIfAvailable(ProblemDetailObjectMappers::createDefault);
    }

    public static ObjectMapper createDefault() {
        return JsonMapper.builder()
                .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
                .build();
    }
}
