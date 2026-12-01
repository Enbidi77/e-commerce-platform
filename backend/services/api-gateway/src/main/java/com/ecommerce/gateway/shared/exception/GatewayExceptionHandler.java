package com.ecommerce.gateway.shared.exception;

import com.ecommerce.common.observability.BusinessPlatformException;
import com.ecommerce.common.observability.ProblemDetailFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

/**
 * Translates gateway exceptions into RFC 9457 Problem Details payloads.
 */
@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(BusinessPlatformException.class)
    public ProblemDetail handlePlatformException(BusinessPlatformException ex) {
        return ProblemDetailFactory.create(ex);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ProblemDetail handleValidationException(WebExchangeBindException ex) {
        return ProblemDetailFactory.create(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Validation Failed",
                "Request validation failed with " + ex.getErrorCount() + " error(s).");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return ProblemDetailFactory.create(
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "Forbidden",
                "You do not have permission to access this resource.");
    }
}
