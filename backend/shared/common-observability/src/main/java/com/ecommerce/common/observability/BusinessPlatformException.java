package com.ecommerce.common.observability;

import java.net.URI;
import org.springframework.http.HttpStatusCode;

/**
 * Non-domain base runtime exception carrying RFC 9457 Problem Details metadata.
 */
public class BusinessPlatformException extends RuntimeException {

    private final HttpStatusCode status;
    private final String errorCode;
    private final URI type;
    private final String title;

    public BusinessPlatformException(
            HttpStatusCode status,
            String errorCode,
            String title,
            String detail) {
        this(status, errorCode, URI.create("urn:ecommerce:problem:" + errorCode.toLowerCase()), title, detail, null);
    }

    public BusinessPlatformException(
            HttpStatusCode status,
            String errorCode,
            URI type,
            String title,
            String detail,
            Throwable cause) {
        super(detail, cause);
        this.status = status;
        this.errorCode = errorCode;
        this.type = type;
        this.title = title;
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public URI getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }
}
