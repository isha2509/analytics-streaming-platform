package com.analyticsstreaming.api.schema;

import com.analyticsstreaming.config.RequestIdFilter;
import java.util.Map;

/**
 * Envelope shared by every API. Each API only supplies its own result type.
 * resultCount is the total across all pages; nextCursor is null on the last page.
 */
public record ApiResponse<T>(Metadata metadata, long resultCount, T result, String nextCursor) {

    public record Metadata(String requestId, Map<String, String> appliedFilters) {
    }

    public static <T> ApiResponse<T> of(T result, long resultCount, String nextCursor, Map<String, String> appliedFilters) {
        Metadata metadata = new Metadata(RequestIdFilter.currentRequestId(), appliedFilters);
        return new ApiResponse<>(metadata, resultCount, result, nextCursor);
    }
}
