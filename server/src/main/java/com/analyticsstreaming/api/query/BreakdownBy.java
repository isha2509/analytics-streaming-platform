package com.analyticsstreaming.api.query;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Size of each time bucket. Each size has a default window (used when from is missing)
 * and a maximum range, so one request never returns an unbounded number of buckets.
 */
public enum BreakdownBy {
    MINUTE(ChronoUnit.MINUTES, Duration.ofMinutes(60), Duration.ofDays(1)),
    HOUR(ChronoUnit.HOURS, Duration.ofHours(24), Duration.ofDays(31)),
    DAY(ChronoUnit.DAYS, Duration.ofDays(30), Duration.ofDays(366));

    private final ChronoUnit unit;
    private final Duration defaultWindow;
    private final Duration maxRange;

    BreakdownBy(ChronoUnit unit, Duration defaultWindow, Duration maxRange) {
        this.unit = unit;
        this.defaultWindow = defaultWindow;
        this.maxRange = maxRange;
    }

    public static Optional<BreakdownBy> parse(String value) {
        return Arrays.stream(values()).filter(b -> b.value().equals(value)).findFirst();
    }

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Duration defaultWindow() {
        return defaultWindow;
    }

    public Duration maxRange() {
        return maxRange;
    }

    // Buckets are UTC, so a DAY bucket runs from 00:00Z to 00:00Z.
    public Instant bucketStart(Instant instant) {
        return instant.truncatedTo(unit);
    }
}
