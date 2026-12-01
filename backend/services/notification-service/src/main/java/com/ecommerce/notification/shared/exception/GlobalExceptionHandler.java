package com.ecommerce.notification.shared.exception;

import com.ecommerce.common.observability.BusinessPlatformException;
import com.ecommerce.common.observability.ProblemDetailFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates exceptions into RFC 9457 Problem Details payloads.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessPlatformException.class)
    public ProblemDetail handlePlatformException(BusinessPlatformException ex) {
        return ProblemDetailFactory.create(ex);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        return ProblemDetailFactory.create(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Validation Failed",
                "Request validation failed with " + ex.getBindingResult().getErrorCount() + " error(s).");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return ProblemDetailFactory.create(
                HttpStatus.BAD_REQUEST,
                "INVALID_NOTIFICATION_REQUEST",
                "Invalid Notification Request",
                ex.getMessage());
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
