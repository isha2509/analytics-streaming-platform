package com.analyticsstreaming.api.query;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The click-to-basket input type: built by ClickToBasketValidator from the raw URL params,
 * checked and with every default applied. Range is [from, to).
 */
public record ClickToBasketQuery(String campaignId, Instant from, Instant to, BreakdownBy breakdownBy,
                                 int pageSize, Instant after) {

    public static final int DEFAULT_PAGE_SIZE = 100;
    public static final int MAX_PAGE_SIZE = 500;

    // Missing "to" means now. Missing "from" goes back one default window and starts on a bucket boundary.
    public static ClickToBasketQuery withDefaults(String campaignId, Instant from, Instant to, BreakdownBy breakdownBy,
                                                  Integer pageSize, Instant after, Instant now) {
        BreakdownBy breakdown = breakdownBy != null ? breakdownBy : BreakdownBy.MINUTE;
        Instant end = to != null ? to : now;
        Instant start = from != null ? from : breakdown.bucketStart(end.minus(breakdown.defaultWindow()));
        int size = pageSize != null ? pageSize : DEFAULT_PAGE_SIZE;
        return new ClickToBasketQuery(campaignId, start, end, breakdown, size, after);
    }

    public Map<String, String> appliedFilters() {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("from", from.toString());
        filters.put("to", to.toString());
        filters.put("breakdownBy", breakdownBy.value());
        filters.put("pageSize", String.valueOf(pageSize));
        return filters;
    }
}
