# NST-11 · FR-5: get an account and its balance

- **Old ID:** LED-011
- **Epic:** E2 Balance and statement (FR-5)
- **Type:** Story
- **Status:** ✅ Done (merged 2026-12-08, PR #5; commit `70b55ef`)
- **Assignee:** Agshin
- **Depends on:** NST-9, NST-10
- **FRD:** FR-5, §8.4.2

## Business requirement

`account-service` shows the balance each time a customer opens the app. It asks the ledger: "what is in account X now?"

The ledger reads the account by `code` and returns the balance **stored** on it. It never adds up old lines. An unknown `code` gives a clear `404`.

## The request

`GET /api/v1/accounts/{code}`, for example `GET /api/v1/accounts/CUST:A:AVAILABLE`. No body. The `code` may contain `:`.

## The answer: `200`

```json
{ "code": "CUST:A:AVAILABLE", "type": "LIABILITY", "normalSide": "CREDIT", "currency": "PLN",
  "balance": { "value": "69.00", "currency": "PLN" }, "readAt": "2026-11-01T10:16:00Z" }
```

- `code`, `type`, `currency`, `normalSide`: from the stored account, same as the `201` of NST-9.
- `balance`: the stored balance as a string with the currency decimals (`"69.00"`, JPY `"69"`).
- `readAt`: the time of the read. It replaces `createdAt` here.
- Header `Cache-Control: no-store`. An old balance is a wrong balance.

## The error: `404`

Unknown `code`, for example `GET /api/v1/accounts/CUST:X:AVAILABLE`:

```json
{ "traceId": "...",
  "timestamp": "2026-11-22T10:15:00Z",
  "error": {
    "status": "404",
    "code": "LDG3001",
    "category": "NOT_FOUND",
    "details": [
      { "target": "account:CUST:X:AVAILABLE",
        "violation": "ACCOUNT_NOT_FOUND",
        "message": "The account was not found." } ] } }
```

- `status`, `code`, `category`: from `ErrorCode.LDG3001` (it exists).
- `target` is `account:` plus the code from the URL.
- `message` is fixed and lives in `ValidationMessages.properties` (key `ACCOUNT_NOT_FOUND`).
- No top-level `message` (FRD v1.8).

## Acceptance criteria
- [x] A new account: `200`, balance `0.00`, the right `normalSide`.
- [x] A code with `:` in the path works.
- [x] Unknown code: `404 LDG3001`.
- [x] The answer has `Cache-Control: no-store`.
- Later, in NST-21 (entries exist then): AC-5.1 balance `69.00` after example 2, and AC-5.3 stored balance equals the sum of postings.

## For the developer
`AccountRepository.findByCode` exists (NST-10) and returns `Optional<Account>`.
