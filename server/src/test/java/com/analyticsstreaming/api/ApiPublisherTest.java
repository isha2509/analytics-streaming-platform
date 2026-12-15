package com.analyticsstreaming.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.analyticsstreaming.api.error.ApiExceptionHandler;
import com.analyticsstreaming.api.handlers.ClickToBasketHandler;
import com.analyticsstreaming.api.handlers.IngestHandler;
import com.analyticsstreaming.api.validation.ClickToBasketValidator;
import com.analyticsstreaming.api.validation.EntitlementCheck;
import com.analyticsstreaming.api.validation.HeaderAuthenticator;
import com.analyticsstreaming.api.validation.IngestValidator;
import com.analyticsstreaming.config.RequestIdFilter;
import com.analyticsstreaming.core.datasource.FileClickToBasketDataSource;
import com.analyticsstreaming.core.entitlement.InMemoryEntitlementStore;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Runs the real handlers end to end, without starting a server. */
class ApiPublisherTest {

    private static final String USER_ID = HeaderAuthenticator.HEADER;
    private static final String BRAND_USER = "brand-user";
    private static final String MYNTRA_USER = "myntra-user";
    private static final String CLICK_TO_BASKET = "/v1/campaigns/amazon-product/click-to-basket";

    @TempDir
    Path tempDir;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        HeaderAuthenticator authenticator = new HeaderAuthenticator();
        EntitlementCheck entitlementCheck = new EntitlementCheck(new InMemoryEntitlementStore());
        FileClickToBasketDataSource dataSource = new FileClickToBasketDataSource(tempDir.resolve("data.csv").toString());
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T10:30:00Z"), ZoneOffset.UTC);
        ApiPublisher publisher = new ApiPublisher(
                new ClickToBasketHandler(authenticator, entitlementCheck, new ClickToBasketValidator(clock), dataSource),
                new IngestHandler(authenticator, entitlementCheck, new IngestValidator(), dataSource));
        mockMvc = MockMvcBuilders.standaloneSetup(publisher)
                .setControllerAdvice(new ApiExceptionHandler())
                .addFilters(new RequestIdFilter())
                .build();
    }

    @Test
    void ingestThenFetchReturnsTheEnvelope() throws Exception {
        mockMvc.perform(post(CLICK_TO_BASKET).header(USER_ID, BRAND_USER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rows": [
                                  {"minute": "2026-12-15T10:00:00Z", "clicks": 40, "clickToBasket": 10},
                                  {"minute": "2026-12-15T10:01:00Z", "clicks": 20, "clickToBasket": 2}
                                ]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultCount").value(2));

        mockMvc.perform(get(CLICK_TO_BASKET).header(USER_ID, BRAND_USER).header("X-Request-Id", "test-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "test-123"))
                .andExpect(jsonPath("$.metadata.requestId").value("test-123"))
                .andExpect(jsonPath("$.metadata.appliedFilters.breakdownBy").value("minute"))
                .andExpect(jsonPath("$.resultCount").value(2))
                .andExpect(jsonPath("$.result.summary.clickToBasket").value(12))
                .andExpect(jsonPath("$.result.data[0].bucketStart").value("2026-12-15T10:00:00Z"))
                .andExpect(jsonPath("$.result.data[0].clickToBasketRate").value(0.25))
                .andExpect(jsonPath("$.nextCursor").doesNotExist());
    }

    @Test
    void missingUserIdIs401() throws Exception {
        mockMvc.perform(get(CLICK_TO_BASKET))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));
    }

    @Test
    void blankUserIdIs401() throws Exception {
        mockMvc.perform(get(CLICK_TO_BASKET).header(USER_ID, "  "))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));
    }

    @Test
    void campaignOutsideEntitlementIs403() throws Exception {
        mockMvc.perform(get(CLICK_TO_BASKET).header(USER_ID, MYNTRA_USER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("NOT_ENTITLED"));
    }

    @Test
    void invalidFilterIs400WithDetails() throws Exception {
        mockMvc.perform(get(CLICK_TO_BASKET).param("breakdownBy", "week").header(USER_ID, BRAND_USER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_FILTER"))
                .andExpect(jsonPath("$.error.details[0].field").value("breakdownBy"));
    }
}
