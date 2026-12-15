package com.analyticsstreaming.api.error;

import com.analyticsstreaming.api.schema.ErrorResponse.FieldError;
import java.util.List;

/** The one exception every step of the API flow throws; ApiExceptionHandler turns it into an ErrorResponse. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final List<FieldError> details;

    private ApiException(ErrorCode code, String message, List<FieldError> details) {
        super(message);
        this.code = code;
        this.details = details;
    }

    public static ApiException unauthenticated(String message) {
        return new ApiException(ErrorCode.UNAUTHENTICATED, message, List.of());
    }

    // Unknown campaigns get the same answer, so callers cannot probe which campaigns exist.
    public static ApiException notEntitled(String campaignId) {
        return new ApiException(ErrorCode.NOT_ENTITLED, "You don't have access to campaign " + campaignId + ".", List.of());
    }

    public static ApiException invalidFilters(List<FieldError> details) {
        return new ApiException(ErrorCode.INVALID_FILTER, "One or more filters are invalid.", List.copyOf(details));
    }

    public static ApiException invalidBody(List<FieldError> details) {
        return new ApiException(ErrorCode.INVALID_BODY, "The request body is invalid.", List.copyOf(details));
    }

    public ErrorCode code() {
        return code;
    }

    public List<FieldError> details() {
        return details;
    }
}
