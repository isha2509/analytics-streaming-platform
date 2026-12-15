package com.analyticsstreaming.api.schema;

import com.analyticsstreaming.api.error.ErrorCode;
import com.analyticsstreaming.config.RequestIdFilter;
import java.util.List;
import java.util.Map;

/** Error envelope shared by every API: same metadata block, then the error. */
public record ErrorResponse(ApiResponse.Metadata metadata, ErrorBody error) {

    public record ErrorBody(int status, ErrorCode code, String message, List<FieldError> details) {
    }

    public record FieldError(String field, String issue) {
    }

    public static ErrorResponse of(int status, ErrorCode code, String message, List<FieldError> details) {
        ApiResponse.Metadata metadata = new ApiResponse.Metadata(RequestIdFilter.currentRequestId(), Map.of());
        return new ErrorResponse(metadata, new ErrorBody(status, code, message, details));
    }
}
