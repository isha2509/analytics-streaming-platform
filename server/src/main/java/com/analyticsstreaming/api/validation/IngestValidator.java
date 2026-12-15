package com.analyticsstreaming.api.validation;

import com.analyticsstreaming.api.error.ApiException;
import com.analyticsstreaming.api.schema.ErrorResponse.FieldError;
import com.analyticsstreaming.api.schema.IngestRequest;
import com.analyticsstreaming.api.schema.MinuteCount;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Step 3 of the ingest API: checks every row and converts it to a MinuteCount. */
@Component
public class IngestValidator {

    public static final int MAX_ROWS = 1_000;
    private static final Logger LOG = LoggerFactory.getLogger(IngestValidator.class);

    public List<MinuteCount> validate(IngestRequest request) {
        List<FieldError> errors = new ArrayList<>();
        List<IngestRequest.Row> rows = request == null ? null : request.rows();
        if (rows == null || rows.isEmpty() || rows.size() > MAX_ROWS) {
            errors.add(new FieldError("rows", "must have 1 to " + MAX_ROWS + " rows"));
            throw ApiException.invalidBody(errors);
        }
        List<MinuteCount> minutes = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            MinuteCount minute = toMinuteCount("rows[" + i + "]", rows.get(i), errors);
            if (minute != null) {
                minutes.add(minute);
            }
        }
        if (!errors.isEmpty()) {
            throw ApiException.invalidBody(errors);
        }
        LOG.debug("Valid ingest of {} rows", minutes.size());
        return minutes;
    }

    private static MinuteCount toMinuteCount(String path, IngestRequest.Row row, List<FieldError> errors) {
        if (row == null) {
            errors.add(new FieldError(path, "must not be empty"));
            return null;
        }
        int errorsBefore = errors.size();
        Instant minute = parseMinute(path, row.minute(), errors);
        if (row.clicks() == null || row.clicks() < 0) {
            errors.add(new FieldError(path + ".clicks", "must be zero or more"));
        }
        if (row.clickToBasket() == null || row.clickToBasket() < 0) {
            errors.add(new FieldError(path + ".clickToBasket", "must be zero or more"));
        } else if (row.clicks() != null && row.clickToBasket() > row.clicks()) {
            errors.add(new FieldError(path + ".clickToBasket", "cannot be more than clicks"));
        }
        return errors.size() == errorsBefore ? new MinuteCount(minute, row.clicks(), row.clickToBasket()) : null;
    }

    private static Instant parseMinute(String path, String value, List<FieldError> errors) {
        Instant minute = value == null ? null : toInstant(value);
        if (minute != null && minute.equals(minute.truncatedTo(ChronoUnit.MINUTES))) {
            return minute;
        }
        errors.add(new FieldError(path + ".minute", "must be a whole UTC minute, for example 2026-12-15T10:42:00Z"));
        return null;
    }

    private static Instant toInstant(String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
