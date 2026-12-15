package com.analyticsstreaming.api.validation;

import com.analyticsstreaming.api.error.ApiException;
import com.analyticsstreaming.api.query.BreakdownBy;
import com.analyticsstreaming.api.query.ClickToBasketQuery;
import com.analyticsstreaming.api.query.PageCursor;
import com.analyticsstreaming.api.schema.ErrorResponse.FieldError;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Step 3 of the click-to-basket API: checks every filter, applies defaults, then checks the range.
 * All problems are reported together so the client can fix them in one go.
 */
@Component
public class ClickToBasketValidator {

    private static final Logger LOG = LoggerFactory.getLogger(ClickToBasketValidator.class);
    private static final Set<String> SUPPORTED = Set.of("from", "to", "breakdownBy", "pageSize", "cursor");

    private final Clock clock;

    public ClickToBasketValidator(Clock clock) {
        this.clock = clock;
    }

    /** Takes the URL query parameters exactly as received and returns the checked query. */
    public ClickToBasketQuery validate(String campaignId, Map<String, String> params) {
        List<FieldError> errors = new ArrayList<>();
        Set<String> unknown = new TreeSet<>(params.keySet());
        unknown.removeAll(SUPPORTED);
        unknown.forEach(name -> errors.add(new FieldError(name, "is not a supported filter")));
        Instant from = parseInstant("from", params.get("from"), errors);
        Instant to = parseInstant("to", params.get("to"), errors);
        BreakdownBy breakdownBy = parseBreakdownBy(params.get("breakdownBy"), errors);
        Integer pageSize = parsePageSize(params.get("pageSize"), errors);
        Instant after = parseCursor(params.get("cursor"), errors);
        throwIfAny(errors);

        ClickToBasketQuery query = ClickToBasketQuery.withDefaults(campaignId, from, to, breakdownBy, pageSize, after, clock.instant());
        checkRange(query, errors);
        throwIfAny(errors);
        LOG.debug("Valid query {}", query);
        return query;
    }

    private static Instant parseInstant(String field, String value, List<FieldError> errors) {
        if (value == null) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            errors.add(new FieldError(field, "must be an ISO-8601 UTC time, for example 2026-12-15T10:00:00Z"));
            return null;
        }
    }

    private static BreakdownBy parseBreakdownBy(String value, List<FieldError> errors) {
        if (value == null) {
            return null;
        }
        return BreakdownBy.parse(value).orElseGet(() -> {
            errors.add(new FieldError("breakdownBy", "must be minute, hour or day"));
            return null;
        });
    }

    private static Integer parsePageSize(String value, List<FieldError> errors) {
        if (value == null) {
            return null;
        }
        Integer size = toInteger(value);
        if (size != null && size >= 1 && size <= ClickToBasketQuery.MAX_PAGE_SIZE) {
            return size;
        }
        errors.add(new FieldError("pageSize", "must be a whole number from 1 to " + ClickToBasketQuery.MAX_PAGE_SIZE));
        return null;
    }

    private static Integer toInteger(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Instant parseCursor(String value, List<FieldError> errors) {
        if (value == null) {
            return null;
        }
        return PageCursor.decode(value).orElseGet(() -> {
            errors.add(new FieldError("cursor", "is not a valid cursor"));
            return null;
        });
    }

    private static void checkRange(ClickToBasketQuery query, List<FieldError> errors) {
        if (!query.from().isBefore(query.to())) {
            errors.add(new FieldError("from", "must be before to"));
            return;
        }
        Duration maxRange = query.breakdownBy().maxRange();
        if (Duration.between(query.from(), query.to()).compareTo(maxRange) > 0) {
            errors.add(new FieldError("to", "range is longer than " + maxRange.toDays() + " day(s) allowed for breakdownBy="
                    + query.breakdownBy().value()));
        }
        if (query.after() != null && (query.after().isBefore(query.from()) || !query.after().isBefore(query.to()))) {
            errors.add(new FieldError("cursor", "does not belong to this time range"));
        }
    }

    private static void throwIfAny(List<FieldError> errors) {
        if (!errors.isEmpty()) {
            throw ApiException.invalidFilters(errors);
        }
    }
}
