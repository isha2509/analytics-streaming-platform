package com.analyticsstreaming.api.error;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
    NOT_ENTITLED(HttpStatus.FORBIDDEN),
    INVALID_FILTER(HttpStatus.BAD_REQUEST),
    INVALID_BODY(HttpStatus.BAD_REQUEST),
    UNSUPPORTED_REQUEST(HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
