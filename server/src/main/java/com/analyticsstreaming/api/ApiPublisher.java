package com.analyticsstreaming.api;

import com.analyticsstreaming.api.handlers.ClickToBasketHandler;
import com.analyticsstreaming.api.handlers.IngestHandler;
import com.analyticsstreaming.api.schema.ApiResponse;
import com.analyticsstreaming.api.schema.ClickToBasketResult;
import com.analyticsstreaming.api.schema.IngestRequest;
import com.analyticsstreaming.api.schema.MinuteCount;
import com.analyticsstreaming.api.validation.HeaderAuthenticator;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Every endpoint this service publishes. Each one only passes the raw input to its handler,
 * so authentication, entitlement and validation all happen inside the handler flow, in that order.
 */
@RestController
@RequestMapping("/v1/campaigns/{campaignId}")
public class ApiPublisher {

    private final ClickToBasketHandler clickToBasketHandler;
    private final IngestHandler ingestHandler;

    public ApiPublisher(ClickToBasketHandler clickToBasketHandler, IngestHandler ingestHandler) {
        this.clickToBasketHandler = clickToBasketHandler;
        this.ingestHandler = ingestHandler;
    }

    @GetMapping("/click-to-basket")
    public ApiResponse<ClickToBasketResult> getClickToBasket(
            @PathVariable String campaignId,
            @RequestParam Map<String, String> filters,
            @RequestHeader(name = HeaderAuthenticator.HEADER, required = false) String userId) {
        return clickToBasketHandler.handle(userId, campaignId, filters);
    }

    @PostMapping("/click-to-basket")
    public ApiResponse<List<MinuteCount>> ingestClickToBasket(
            @PathVariable String campaignId,
            @RequestBody IngestRequest body,
            @RequestHeader(name = HeaderAuthenticator.HEADER, required = false) String userId) {
        return ingestHandler.handle(userId, campaignId, body);
    }
}
