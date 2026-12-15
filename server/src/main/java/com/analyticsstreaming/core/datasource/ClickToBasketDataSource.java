package com.analyticsstreaming.core.datasource;

import com.analyticsstreaming.api.query.ClickToBasketQuery;
import com.analyticsstreaming.api.schema.ClickToBasketRow;
import com.analyticsstreaming.api.schema.MinuteCount;
import java.util.List;

/**
 * Storage for per-minute click-to-basket counts. Grouping into buckets and paging sit behind this
 * interface, so a ClickHouse version can do both in SQL (GROUP BY toStartOfHour, LIMIT).
 */
public interface ClickToBasketDataSource {

    Page fetch(ClickToBasketQuery query);

    void save(String campaignId, List<MinuteCount> minutes);

    /** One page of buckets, plus totals across the whole range. */
    record Page(List<ClickToBasketRow> rows, long totalBuckets, long totalClickToBasket, boolean hasMore) {
    }
}
