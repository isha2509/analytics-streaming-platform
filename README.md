# Analytics streaming platform

A sample service from the real-time analytics streaming design: the **click-to-basket** API, plus a thin Angular client that shows it live.

Click to basket = customers who added the advertised product to their cart after clicking the ad (last click, within 30 minutes). In the full design a stream job works this out per minute; this service serves those per-minute counts.

```
analytics-streaming-platform/
  server/   Java 21, Spring Boot 4.1, Maven
  client/   Angular 22, TypeScript
```

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/v1/campaigns/{campaignId}/click-to-basket` | Click to basket per time bucket |
| POST | `/v1/campaigns/{campaignId}/click-to-basket` | Test only: ingest per-minute counts |

Headers: `X-User-Id: <user ID>` (required; demo stand-in for a signed token), `X-Request-Id` (optional; generated if missing, echoed back and written in every log line).

GET filters (all optional):

| Filter | Values | Default |
|---|---|---|
| `breakdownBy` | `minute`, `hour`, `day` | `minute` |
| `to` | ISO-8601 UTC | now |
| `from` | ISO-8601 UTC | `to` minus 60 minutes, 24 hours or 30 days (by breakdown) |
| `pageSize` | 1 to 500 | 100 |
| `cursor` | `nextCursor` from the previous page | first page |

Sample response:

```json
{
  "metadata": { "requestId": "demo-001", "appliedFilters": { "from": "2026-12-14T00:00:00Z", "to": "2026-12-15T00:00:00Z", "breakdownBy": "hour", "pageSize": "6" } },
  "resultCount": 24,
  "result": {
    "summary": { "clickToBasket": 8350 },
    "data": [ { "bucketStart": "2026-12-14T00:00:00Z", "clicks": 1477, "clickToBasket": 306, "clickToBasketRate": 0.2072 } ]
  },
  "nextCursor": "MjAyNi0xMi0xNFQwNTowMDowMFo"
}
```

`resultCount` and `summary` cover the whole range; `data` is one page. Every error has the same shape:

```json
{
  "metadata": { "requestId": "demo-002" },
  "error": { "status": 400, "code": "INVALID_FILTER", "message": "One or more filters are invalid.",
             "details": [ { "field": "breakdownBy", "issue": "must be minute, hour or day" } ] }
}
```

Codes: `UNAUTHENTICATED` (401), `NOT_ENTITLED` (403, also for unknown campaigns), `INVALID_FILTER` / `INVALID_BODY` (400), `INTERNAL_ERROR` (500).

## How a request flows

`ApiPublisher` lists every endpoint and hands the raw input to that API's handler. Every handler extends `ApiHandler`, which runs the same steps in order:

1. **Authenticate** (`HeaderAuthenticator`): read the user ID from `X-User-Id`; a missing or blank header is a 401. The header is trusted as sent, which is fine for a demo only.
2. **Entitle** (`EntitlementCheck`): ask the `EntitlementStore` whether this user may see this campaign.
3. **Validate** (per API): check every filter, report all problems together, apply defaults.
4. **Execute** (per API): query the data source and build the response envelope.

Any step throws `ApiException`; `ApiExceptionHandler` turns it into the error shape above.

**How breakdownBy is handled.** `BreakdownBy` holds, for each size, the default window (used when `from` is missing), the maximum range (1 day, 31 days, 366 days) and how to find a bucket's start. The validator applies the default and rejects ranges that are too long. The data source groups the stored minutes into buckets of that size, then pages through them by time: the cursor is the start of the last bucket returned, so pages stay stable while new minutes keep arriving.

## What is mocked

| Real design | Here |
|---|---|
| ClickHouse | `FileClickToBasketDataSource`: one CSV file, `server/data/click-to-basket.csv`, seeded with 14 Dec 2026 |
| Stream job writing per-minute counts | The POST ingest endpoint |
| Entitlements table (DynamoDB) | `InMemoryEntitlementStore` with three hardcoded users |
| Cognito tokens (RS256 JWT, subject = user ID) | `X-User-Id` header, not verified |

Both stores sit behind interfaces (`ClickToBasketDataSource`, `EntitlementStore`), so a real implementation replaces the mock without other changes.

## Run locally

Needs Java 21, Maven 3.9+ and Node 22+.

```
cd server
mvn spring-boot:run          # http://localhost:8080
```

```
cd client
npm install
npm start                    # http://localhost:4200, calls to /v1 go to the server
```

## Test

- Server unit tests: `cd server` then `mvn test`
- Client unit tests: `cd client` then `npm test -- --watch=false`
- Sample calls: `server/requests.http` (IntelliJ or VS Code REST Client) has the demo user IDs and 200, 400, 401 and 403 calls.
- In the UI:
  1. Click **Ingest sample data**; the new minutes appear in the live grid within 5 seconds.
  2. Switch the breakdown to **day** (last 30 days) to see the seeded day, 14 Dec 2026. Custom date ranges are API-only (see `server/requests.http`).
  3. Pick a campaign the user is not entitled to (for example `brand-user` with `myntra-product`) to see the 403 banner.

| Demo user | Campaigns |
|---|---|
| `brand-user` | `amazon-product`, `flipkart-product` |
| `flipkart-user` | `flipkart-product` |
| `myntra-user` | `myntra-product` |
