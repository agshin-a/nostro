# NST-10 · FR-1: safe retry and conflict

- **Old ID:** LED-010
- **Epic:** E1 Accounts (FR-1)
- **Type:** Story
- **Status:** ✅ Done (merged 2026-12-08, PR #4; commit `b9f6397`)
- **Assignee:** Agshin
- **Depends on:** NST-9
- **FRD:** FR-1, BR-1.5, BR-1.6, §2.10, §8.3 (v1.9)

## Business requirement

A network can lose the answer. `account-service` sends "create account", the ledger makes it, the answer is lost, and `account-service` sends the same request again.

- Same data again: this is a retry. No error and no second account. The ledger says "it is already there" and returns the account.
- Same `code` with a different type or currency: this is a mistake at the caller. The ledger refuses and leaves the old account as it is.
- Two requests with the same new `code` at the same moment: still only one account. Two accounts with one `code` could send money to the wrong one.

## Rules
- **BR-1.5 (retry):** same `code`, same type and currency: answer `200` with the existing account. (A new account is `201`.)
- **BR-1.6 (conflict):** same `code`, different type or currency: `409 LDG2003`. The account is unchanged.
- **BR-1.1 (unique code):** the database enforces it (`code` is `UNIQUE`), not Java (FRD §2.10).

## The answers

**`200`:** same body as the `201` of NST-9, filled from the account **already in the database**.

**`409`:** example, the account exists with `PLN` and the request says `EUR`:

```json
{ "traceId": "...",
  "timestamp": "2026-11-22T10:15:00Z",
  "error": {
    "status": "409",
    "code": "LDG2003",
    "category": "BUSINESS",
    "details": [
      { "target": "account:CUST:123:AVAILABLE",
        "violation": "CURRENCY_DIFFERS",
        "message": "The account exists with a different currency." } ] } }
```

Example when **both** are different, the account exists as `LIABILITY` / `PLN` and the request says `ASSET` / `EUR`:

```json
{ "traceId": "...",
  "timestamp": "2026-11-22T10:15:00Z",
  "error": {
    "status": "409",
    "code": "LDG2003",
    "category": "BUSINESS",
    "details": [
      { "target": "account:CUST:123:AVAILABLE",
        "violation": "TYPE_DIFFERS",
        "message": "The account exists with a different type." },
      { "target": "account:CUST:123:AVAILABLE",
        "violation": "CURRENCY_DIFFERS",
        "message": "The account exists with a different currency." } ] } }
```

- `status`, `code`, `category`: from `ErrorCode.LDG2003`. No new code.
- There is no top-level `message` (FRD v1.8).
- `details`: one item for each difference. Both different means two items.

| `violation` | `message` (fixed, in `ValidationMessages.properties`) |
|---|---|
| `TYPE_DIFFERS` | The account exists with a different type. |
| `CURRENCY_DIFFERS` | The account exists with a different currency. |

- `target` is `account:` plus the account `code`. It is the same in every item.
- Order in `details`: `TYPE_DIFFERS` first, then `CURRENCY_DIFFERS`.

## Acceptance criteria
- [x] AC-1.2 same request twice: second answer is `200`, same account, one row.
- [x] AC-1.3 same code, currency `EUR`: `409 LDG2003`, one item `CURRENCY_DIFFERS`, account unchanged.
- [x] Same code, different type: `409 LDG2003`, one item `TYPE_DIFFERS`.
- [x] Same code, different type and currency: `409 LDG2003`, two items: `TYPE_DIFFERS`, `CURRENCY_DIFFERS`.
- [x] Two parallel requests with the same new code: one row, no `500`.

## Notes for the developer
- Do this before any real caller uses `POST /accounts`. Today a second request with the same `code` gets a `500`.
- The data is already safe (`UNIQUE`). This ticket changes only the **answer**.
- Chosen way: insert first, catch `DuplicateKeyException` in `AccountService`, read the old account, compare. (The other way, `INSERT ... ON CONFLICT`, is a later experiment.)
- Why this way: when two requests arrive together, only the database can say who was first. Reading first and then inserting leaves a gap where both see "no account". Insert first has no gap.
- How the code knows `201` or `200`: the service returns `SaveAccountResult(response, created)`. The controller picks the status from `created`.
- Proof: 9 service tests (retry and the three `409` cases). By hand: `201`, then `200`, three `409` cases, and two parallel requests gave `201` and `200` with one row in the database (2026-12-05).
