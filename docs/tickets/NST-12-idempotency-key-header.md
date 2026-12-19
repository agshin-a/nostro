# NST-12 · `Idempotency-Key` header

- **Old ID:** LED-012
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-6
- **FRD:** §2.9, §8.2, §8.3

## Business requirement

`payment-service` asks the ledger to post a transfer. The ledger saves it, but the answer is lost on the network. `payment-service` sends the same request again. Without protection, the customer pays twice.

The fix: every request that moves money carries a **key**, an ID chosen by the caller (for example `pay-777`). The same key means "this is the same request as before".

This ticket does only the first part: **the key must be there, and it must be valid.** What the ledger does with a key it has seen is NST-15.

## Rules
- The key is in the header `Idempotency-Key`, not in the body. It is not business data, and the body stays as the caller sent it.
- Missing, empty, or only spaces: `400`, nothing is processed.
- At most 100 characters.
- Applies to `POST /journal-entries` (and later to the reversal). **Not** to `POST /accounts`: there the unique `code` does the same job.

## The request

`POST /api/v1/journal-entries` with the header `Idempotency-Key: pay-777`.

The endpoint does not exist yet (NST-14 builds it). For this ticket it is a **temporary** one: it checks the header and answers `204 No Content`. NST-13 and NST-14 replace it.

## The errors: `400`

Key missing, empty or only spaces:

```json
{ "traceId": "placeholder",
  "timestamp": "2026-12-08T10:15:00Z",
  "error": {
    "status": "400",
    "code": "NOS1000",
    "category": "VALIDATION",
    "details": [
      { "target": "header:Idempotency-Key",
        "violation": "REQUIRED",
        "message": "A value is required." } ] } }
```

Key longer than 100 characters:

```json
{ "traceId": "placeholder",
  "timestamp": "2026-12-08T10:15:00Z",
  "error": {
    "status": "400",
    "code": "NOS1000",
    "category": "VALIDATION",
    "details": [
      { "target": "header:Idempotency-Key",
        "violation": "TOO_LONG",
        "message": "The value must be at most 100 characters long." } ] } }
```

- `status`, `code`, `category`: from `ErrorCode.NOS1000`.
- `violation` and `message`: from the FRD violation list. `REQUIRED` and `TOO_LONG` already exist in `ValidationMessages.properties` (from NST-8). Fill `{max}` with `100`.
- No top-level `message` (FRD v1.8).
- The error never repeats the key the caller sent.

## Acceptance criteria
- [ ] No header: `400 NOS1000`, one item `header:Idempotency-Key` `REQUIRED`.
- [ ] Empty header (`Idempotency-Key:`) and only spaces: `400`, same item.
- [ ] 101 characters: `400 NOS1000`, one item `TOO_LONG`.
- [ ] 100 characters: accepted, `204`.
- [ ] A valid key reaches the controller method as a parameter.
- [ ] `POST /accounts` works without the header (no change).

## For the developer
- Reasoning to practise: why a header and not a body field? Say it in your own words (FRD §8.2).
- Check that the `400` has the standard shape, not Spring's plain default answer.
