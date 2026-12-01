package com.ecommerce.common.security.test;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

/**
 * {@link WithSecurityContextFactory} for {@link WithPlatformUser}.
 */
public class WithPlatformUserSecurityContextFactory implements WithSecurityContextFactory<WithPlatformUser> {

    @Override
    public SecurityContext createSecurityContext(WithPlatformUser annotation) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(TestJwtFactory.authenticationToken(annotation.subject(), annotation.roles()));
        return context;
    }
}
