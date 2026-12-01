package com.ecommerce.common.security.test;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Shortcut test annotation for authenticating as {@link PlatformRole#ADMIN}.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@WithPlatformUser(subject = "admin-test-1", roles = PlatformRole.ADMIN)
public @interface WithMockAdmin {
}
