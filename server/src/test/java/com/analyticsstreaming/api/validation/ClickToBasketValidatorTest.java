package com.analyticsstreaming.api.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.analyticsstreaming.api.error.ApiException;
import com.analyticsstreaming.api.query.BreakdownBy;
import com.analyticsstreaming.api.query.ClickToBasketQuery;
import com.analyticsstreaming.api.query.PageCursor;
import com.analyticsstreaming.api.schema.ErrorResponse.FieldError;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClickToBasketValidatorTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:42:30Z");
    private final ClickToBasketValidator validator = new ClickToBasketValidator(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void noFiltersMeansLastHourByMinute() {
        ClickToBasketQuery query = validator.validate("amazon-product", Map.of());

        assertThat(query.breakdownBy()).isEqualTo(BreakdownBy.MINUTE);
        assertThat(query.to()).isEqualTo(NOW);
        assertThat(query.from()).isEqualTo(Instant.parse("2026-12-15T09:42:00Z"));
        assertThat(query.pageSize()).isEqualTo(ClickToBasketQuery.DEFAULT_PAGE_SIZE);
    }

    @Test
    void defaultWindowFollowsBreakdown() {
        ClickToBasketQuery query = validator.validate("amazon-product", Map.of("breakdownBy", "day"));

        assertThat(query.from()).isEqualTo(Instant.parse("2026-11-15T00:00:00Z"));
    }

    @Test
    void reportsAllInvalidFiltersTogether() {
        Map<String, String> params = Map.of("from", "yesterday", "breakdownBy", "week", "pageSize", "0", "site", "tesco");

        ApiException e = assertThrows(ApiException.class, () -> validator.validate("amazon-product", params));

        assertThat(e.details()).extracting(FieldError::field).containsExactlyInAnyOrder("site", "from", "breakdownBy", "pageSize");
    }

    @Test
    void rejectsFromAfterTo() {
        Map<String, String> params = Map.of("from", "2026-12-15T06:00:00Z", "to", "2026-12-15T05:00:00Z");

        assertThatThrownBy(() -> validator.validate("amazon-product", params))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("filters are invalid");
    }

    @Test
    void rejectsRangeLongerThanBreakdownAllows() {
        Map<String, String> params = Map.of("from", "2026-12-01T00:00:00Z", "to", "2026-12-15T00:00:00Z", "breakdownBy", "minute");

        assertThatThrownBy(() -> validator.validate("amazon-product", params))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void acceptsCursorInsideRange() {
        Map<String, String> params = new HashMap<>(Map.of("from", "2026-12-15T09:00:00Z", "to", "2026-12-15T10:00:00Z"));
        params.put("cursor", PageCursor.encode(Instant.parse("2026-12-15T09:30:00Z")));

        ClickToBasketQuery query = validator.validate("amazon-product", params);

        assertThat(query.after()).isEqualTo(Instant.parse("2026-12-15T09:30:00Z"));
    }

    @Test
    void rejectsUnreadableCursor() {
        assertThatThrownBy(() -> validator.validate("amazon-product", Map.of("cursor", "not-a-cursor")))
                .isInstanceOf(ApiException.class);
    }
}
