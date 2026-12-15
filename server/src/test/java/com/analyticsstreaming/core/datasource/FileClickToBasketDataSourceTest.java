package com.analyticsstreaming.core.datasource;

import static org.assertj.core.api.Assertions.assertThat;

import com.analyticsstreaming.api.query.BreakdownBy;
import com.analyticsstreaming.api.query.ClickToBasketQuery;
import com.analyticsstreaming.api.schema.ClickToBasketRow;
import com.analyticsstreaming.api.schema.MinuteCount;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileClickToBasketDataSourceTest {

    private static final Instant FROM = Instant.parse("2026-12-15T09:00:00Z");
    private static final Instant TO = Instant.parse("2026-12-15T12:00:00Z");

    @TempDir
    Path tempDir;

    private FileClickToBasketDataSource dataSource;

    @BeforeEach
    void setUp() {
        dataSource = new FileClickToBasketDataSource(tempDir.resolve("data.csv").toString());
        dataSource.save("amazon-product", List.of(
                minute("2026-12-15T09:10:00Z", 10, 2),
                minute("2026-12-15T09:20:00Z", 10, 3),
                minute("2026-12-15T10:05:00Z", 20, 5),
                minute("2026-12-15T11:59:00Z", 4, 1)));
        dataSource.save("flipkart-product", List.of(minute("2026-12-15T09:10:00Z", 99, 99)));
    }

    @Test
    void groupsMinutesIntoHoursForOneCampaign() {
        ClickToBasketDataSource.Page page = dataSource.fetch(query(BreakdownBy.HOUR, 100, null));

        assertThat(page.rows()).containsExactly(
                ClickToBasketRow.of(Instant.parse("2026-12-15T09:00:00Z"), 20, 5),
                ClickToBasketRow.of(Instant.parse("2026-12-15T10:00:00Z"), 20, 5),
                ClickToBasketRow.of(Instant.parse("2026-12-15T11:00:00Z"), 4, 1));
        assertThat(page.rows().getFirst().clickToBasketRate()).isEqualTo(0.25);
    }

    @Test
    void pagesAfterCursorAndKeepsTotalsForWholeRange() {
        ClickToBasketDataSource.Page first = dataSource.fetch(query(BreakdownBy.HOUR, 2, null));
        ClickToBasketDataSource.Page second = dataSource.fetch(query(BreakdownBy.HOUR, 2, first.rows().getLast().bucketStart()));

        assertThat(first.rows()).hasSize(2);
        assertThat(first.hasMore()).isTrue();
        assertThat(second.rows()).extracting(ClickToBasketRow::bucketStart).containsExactly(Instant.parse("2026-12-15T11:00:00Z"));
        assertThat(second.hasMore()).isFalse();
        assertThat(second.totalBuckets()).isEqualTo(3);
        assertThat(second.totalClickToBasket()).isEqualTo(11);
    }

    @Test
    void lastWriteWinsForTheSameMinute() {
        dataSource.save("amazon-product", List.of(minute("2026-12-15T10:05:00Z", 30, 6)));

        ClickToBasketDataSource.Page page = dataSource.fetch(query(BreakdownBy.MINUTE, 100, null));

        assertThat(page.rows()).contains(ClickToBasketRow.of(Instant.parse("2026-12-15T10:05:00Z"), 30, 6));
        assertThat(page.totalBuckets()).isEqualTo(4);
    }

    private static ClickToBasketQuery query(BreakdownBy breakdownBy, int pageSize, Instant after) {
        return new ClickToBasketQuery("amazon-product", FROM, TO, breakdownBy, pageSize, after);
    }

    private static MinuteCount minute(String minute, long clicks, long clickToBasket) {
        return new MinuteCount(Instant.parse(minute), clicks, clickToBasket);
    }
}
