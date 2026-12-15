package com.analyticsstreaming.core.datasource;

import com.analyticsstreaming.api.query.BreakdownBy;
import com.analyticsstreaming.api.query.ClickToBasketQuery;
import com.analyticsstreaming.api.schema.ClickToBasketRow;
import com.analyticsstreaming.api.schema.MinuteCount;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stand-in for ClickHouse: one CSV file of per-minute counts (campaignId,minute,clicks,clickToBasket).
 * The whole file is read per query, which is fine for a demo but not for real volumes.
 */
@Component
public class FileClickToBasketDataSource implements ClickToBasketDataSource {

    private static final Logger LOG = LoggerFactory.getLogger(FileClickToBasketDataSource.class);
    private static final String HEADER = "campaignId,minute,clicks,clickToBasket";

    private final Path file;

    public FileClickToBasketDataSource(@Value("${app.datasource.file}") String file) {
        this.file = Path.of(file);
        createIfMissing();
    }

    // The summary adds up buckets, so a customer converting in two buckets counts twice; ClickHouse would merge unique-count states.
    @Override
    public synchronized Page fetch(ClickToBasketQuery query) {
        List<ClickToBasketRow> buckets = toBuckets(readMinutes(query), query.breakdownBy());
        long totalClickToBasket = sum(buckets, ClickToBasketRow::clickToBasket);
        List<ClickToBasketRow> remaining = buckets.stream()
                .filter(row -> query.after() == null || row.bucketStart().isAfter(query.after()))
                .toList();
        List<ClickToBasketRow> page = remaining.stream().limit(query.pageSize()).toList();
        LOG.debug("Campaign {}: {} buckets in range, returning {}", query.campaignId(), buckets.size(), page.size());
        return new Page(page, buckets.size(), totalClickToBasket, remaining.size() > page.size());
    }

    @Override
    public synchronized void save(String campaignId, List<MinuteCount> minutes) {
        List<String> lines = minutes.stream()
                .map(m -> String.join(",", campaignId, m.minute().toString(), String.valueOf(m.clicks()), String.valueOf(m.clickToBasket())))
                .toList();
        try {
            Files.write(file, lines, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write to " + file, e);
        }
        LOG.info("Saved {} minutes for campaign {}", minutes.size(), campaignId);
    }

    // A minute written again replaces the earlier row (last write wins), so retried ingests are safe.
    private Collection<MinuteCount> readMinutes(ClickToBasketQuery query) {
        Map<Instant, MinuteCount> byMinute = new HashMap<>();
        try (Stream<String> lines = Files.lines(file)) {
            lines.skip(1)
                    .filter(line -> line.startsWith(query.campaignId() + ","))
                    .map(FileClickToBasketDataSource::parse)
                    .filter(m -> !m.minute().isBefore(query.from()) && m.minute().isBefore(query.to()))
                    .forEach(m -> byMinute.put(m.minute(), m));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
        return byMinute.values();
    }

    private static List<ClickToBasketRow> toBuckets(Collection<MinuteCount> minutes, BreakdownBy breakdownBy) {
        Map<Instant, List<MinuteCount>> byBucket = minutes.stream()
                .collect(Collectors.groupingBy(m -> breakdownBy.bucketStart(m.minute()), TreeMap::new, Collectors.toList()));
        return byBucket.entrySet().stream()
                .map(e -> ClickToBasketRow.of(e.getKey(), sum(e.getValue(), MinuteCount::clicks), sum(e.getValue(), MinuteCount::clickToBasket)))
                .toList();
    }

    private static MinuteCount parse(String line) {
        String[] cols = line.split(",");
        return new MinuteCount(Instant.parse(cols[1]), Long.parseLong(cols[2]), Long.parseLong(cols[3]));
    }

    private static <T> long sum(List<T> items, ToLongFunction<T> value) {
        return items.stream().mapToLong(value).sum();
    }

    private void createIfMissing() {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            if (Files.notExists(file)) {
                Files.writeString(file, HEADER + System.lineSeparator());
                LOG.info("Created empty data file {}", file.toAbsolutePath());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + file, e);
        }
    }
}
