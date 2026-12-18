# NST-31 · Post an entry: the accounts must exist and match

- **Old ID:** LED-031
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-30
- **FRD:** BR-2.8, §8.3
- **Part of:** NST-14 (split)

## Business requirement

An entry that names an account the bank does not have, or uses `EUR` on a `PLN` account, is a bug in the caller. The ledger must refuse it with a clear answer, and **write nothing**. Money must never land in a pot that does not exist or in the wrong currency.

## Rules
- BR-2.8 every posting names an existing account, and the posting currency equals the account currency.
- The check runs inside the transaction, before any balance changes.
- The answer is `422`. Nothing is saved.
- If one entry has several wrong postings, `details` lists all of them.

## The errors: `422`

Unknown account (`CUST:ZZZ:AVAILABLE` does not exist):

```json
{ "traceId": "…",
  "timestamp": "2026-12-12T10:15:00Z",
  "error": {
    "status": "422",
    "code": "LDG3001",
    "category": "NOT_FOUND",
    "details": [
      { "target": "account:CUST:ZZZ:AVAILABLE",
        "violation": "NOT_FOUND",
        "message": "The item does not exist." } ] } }
```

Posting currency different from the account currency:

```json
{ "traceId": "…",
  "timestamp": "2026-12-12T10:15:00Z",
  "error": {
    "status": "422",
    "code": "LDG1003",
    "category": "VALIDATION",
    "details": [
      { "target": "body:postings[0].amount.currency",
        "violation": "DIFFERENT_FROM_ACCOUNT",
        "message": "The currency is different from the account's currency." } ] } }
```

- `code`, `category`: from `ErrorCode` (`LDG3001`, `LDG1003`). **Note:** `LDG3001` is `404` for `GET /accounts/{code}` (NST-11), but `422` **inside an entry** (FRD §8.3). The status here must be `422`.
- `violation` and `message` come from the FRD violation list (§8.3). Texts only in `ValidationMessages.properties`.
- No top-level `message` (FRD v1.8).

## Acceptance criteria
- [ ] AC-2.7 a posting in `EUR` on a `PLN` account: `422 LDG1003`; nothing saved.
- [ ] AC-2.8 a posting on an unknown account: `422 LDG3001`; nothing saved.
- [ ] Two wrong postings: `details` has two items.
- [ ] No entry, no posting and no balance change after any of these.
- [ ] Unit tests for each case; each seen red once.

## For the developer
- **Point to settle with Agshin first:** NST-11 uses the violation `ACCOUNT_NOT_FOUND` for `LDG3001`. The FRD table says `NOT_FOUND`. Agree on one and fix the other (FRD first).
- Load all accounts of the entry in **one** query, not one per posting.
