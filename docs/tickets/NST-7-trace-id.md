# NST-7 · `traceId` on every answer

- **Old ID:** LED-007
- **Epic:** E1 Accounts (cross-cutting)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Depends on:** NST-6
- **FRD:** §8.2, §8.3, NFR-8

## Story
As support staff, I want every request to carry one ID that appears in the answer and in the logs, so that I can follow one payment through all services.

## Business requirement

A customer calls support: "my transfer failed". The app shows them a short code, the `traceId`. Support searches the logs for that code and sees every line of that one request, and no other request.

So every answer from the ledger, good or bad, carries a `traceId`. The same value is in the error body and in every log line of that request.

When the caller already has an ID (for example `payment-service` got one from the app), the ledger keeps it. One payment then has one ID in all services.

Today the error body has a fixed text instead: `"placeholder"` and `"placeHolder"` in `GlobalExceptionHandler`. This ticket replaces both.

## Know this first

- **W3C `traceparent`** is the industry standard header for this. Spring Boot, OpenTelemetry, cloud load balancers and API gateways all read and send it. Its shape: `00-<trace-id>-<parent-id>-<flags>`, for example `00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01`.
- The **trace-id** is the second part: 32 lowercase hex characters. It is our `traceId`. We ignore the other parts for now.
- **MDC** (Mapped Diagnostic Context) is a small map of values in the logger. The log pattern can print a value from it on every line. That is how one ID gets into every log line without passing it to each method.

## The rules

- **R1 Caller sends a valid `traceparent`:** `traceId` is its trace-id part.
- **R2 No `traceparent`, or a broken one:** the ledger makes a new `traceId` (32 random lowercase hex characters). Broken means: not the shape above, a trace-id that is not exactly 32 characters, not hex, or a trace-id of all zeros. A broken header is never an error. The request goes on as normal.
- **R3 The answer:** every answer (`200`, `201`, `400`, `404`, `409`, `422`, `500`) has the header `X-Trace-Id` with the `traceId`.
- **R4 The error body:** the `traceId` field holds the same value as the header.
- **R5 The logs:** every log line written while the request runs shows the `traceId`. Lines of other requests never show it.
- **R6 No personal data in logs (NFR-8):** no log line prints a full request body or the request headers.

## Example 1: no header, an error

```
GET /api/v1/accounts/CUST:X:AVAILABLE
```

```json
HTTP/1.1 404 Not Found
X-Trace-Id: 7d2c1f0a9b3e4c5d8e6f7a1b2c3d4e5f
Content-Type: application/json

{ "traceId": "7d2c1f0a9b3e4c5d8e6f7a1b2c3d4e5f",
  "timestamp": "2026-12-25T10:15:00Z",
  "error": {
    "status": "404",
    "code": "LDG3001",
    "category": "NOT_FOUND",
    "details": [
      { "target": "account:CUST:X:AVAILABLE",
        "violation": "ACCOUNT_NOT_FOUND",
        "message": "The account was not found." } ] } }
```

The log line of that request:

```
2026-12-25T10:15:00.123Z  WARN [7d2c1f0a9b3e4c5d8e6f7a1b2c3d4e5f] c.n.l.e.h.GlobalExceptionHandler : ...
```

## Example 2: the caller sends a header, a good answer

```
GET /api/v1/accounts/CUST:A:AVAILABLE
traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01
```

```
HTTP/1.1 200 OK
X-Trace-Id: 4bf92f3577b34da6a3ce929d0e0e4736
Cache-Control: no-store
```

The body is the normal `200` of NST-11. A good answer has no `traceId` field in the body, only the header.

## Scope
- In: rules R1 to R6 for every endpoint of the ledger.
- Out: sending `traceparent` on to other services (the ledger calls no other service yet). Span IDs, Micrometer Tracing, OpenTelemetry and a tracing UI (later, with observability).

## Acceptance criteria
- [ ] **AC-1:** GIVEN no `traceparent` WHEN `GET /api/v1/accounts/CUST:A:AVAILABLE` is sent twice THEN each answer has a 32-hex `X-Trace-Id`, and the two values are different.
- [ ] **AC-2:** GIVEN `traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01` WHEN the same GET is sent THEN `X-Trace-Id` is `4bf92f3577b34da6a3ce929d0e0e4736`.
- [ ] **AC-3:** GIVEN `traceparent: abc`, or an all-zeros trace-id WHEN the GET is sent THEN the answer is the normal `200` with a new `X-Trace-Id` (a broken header is never an error).
- [ ] **AC-4:** GIVEN a new account code WHEN `POST /api/v1/accounts` creates it THEN the `201` has the `X-Trace-Id` header.
- [ ] **AC-5:** GIVEN the unknown account `CUST:X:AVAILABLE` WHEN GET is sent THEN the `404 LDG3001` body `traceId` equals the `X-Trace-Id` header, and no `"placeholder"` is left in the code.
- [ ] **AC-6:** GIVEN two requests one after the other WHEN the log is read THEN the lines of each request show only its own `traceId`.
- [ ] **AC-7:** GIVEN a `POST /api/v1/accounts` request WHEN its log lines are read THEN no line prints the full request body or the request headers.
- [ ] **AC-8:** GIVEN the unit tests of this ticket WHEN `./mvnw test` runs THEN tests for a valid, a missing and a broken `traceparent` are green.

## Notes for the developer
- Open design question for you: where does a "for every request" step belong, and why is it not in the controller?
- Name the MDC key `traceId`. Micrometer Tracing uses the same key and the same `traceparent` header, so moving to it later is a small change.
