package com.analyticsstreaming.api.error;

import com.analyticsstreaming.api.schema.ErrorResponse;
import com.analyticsstreaming.api.schema.ErrorResponse.FieldError;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns every failure into the same ErrorResponse shape. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException e) {
        LOG.warn("Request failed: {} {} {}", e.code(), e.getMessage(), e.details());
        return build(e.code().status(), e.code(), e.getMessage(), e.details());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException e) {
        LOG.warn("Unreadable request body: {}", e.getMessage());
        List<FieldError> details = List.of(new FieldError("body", "is not valid JSON for this endpoint"));
        return build(ErrorCode.INVALID_BODY.status(), ErrorCode.INVALID_BODY, "The request body is invalid.", details);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception e) {
        // Spring's own errors (unknown path, wrong method, wrong content type) keep their status.
        if (e instanceof org.springframework.web.ErrorResponse springError) {
            LOG.warn("Unsupported request: {}", e.getMessage());
            return build(springError.getStatusCode(), ErrorCode.UNSUPPORTED_REQUEST, e.getMessage(), List.of());
        }
        LOG.error("Unexpected error", e);
        return build(ErrorCode.INTERNAL_ERROR.status(), ErrorCode.INTERNAL_ERROR, "Something went wrong. Try again later.", List.of());
    }

    private static ResponseEntity<ErrorResponse> build(HttpStatusCode status, ErrorCode code, String message, List<FieldError> details) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status.value(), code, message, details));
    }
}
