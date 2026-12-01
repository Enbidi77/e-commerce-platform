package com.ecommerce.common.security.test;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.test.context.support.WithSecurityContext;

/**
 * Populates {@link org.springframework.security.core.context.SecurityContextHolder} with a
 * {@link org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken}
 * for the specified subject and {@link PlatformRole}s.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@WithSecurityContext(factory = WithPlatformUserSecurityContextFactory.class)
public @interface WithPlatformUser {

    String subject() default "test-user";

    PlatformRole[] roles() default {PlatformRole.CUSTOMER};
}
