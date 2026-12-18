# NST-32 · Post an entry: no overdraft, and nothing is written

- **Old ID:** LED-032
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-30, NST-31
- **FRD:** BR-2.9, §5 example 3, §8.3
- **Part of:** NST-14 (split)

## Business requirement

A customer cannot spend money they do not have. If an entry would take an account below `0.00`, the ledger refuses the **whole** entry. It is not a bug of the caller. It is a normal business answer, and `payment-service` tells the customer "insufficient funds".

The most important proof in this ticket: after the refusal, **nothing** changed. No entry, no posting, no balance.

## Rules
- BR-2.9 after the entry, no account with `allowNegative = false` may be below `0`.
- The check uses each account's **net** effect. The same account may appear on more than one line.
- Accounts with `allowNegative = true` (bank accounts) may go below `0`.
- The check runs on the **locked** balances, inside the transaction. The whole transaction is rolled back.

## The error: `422`

A has `69.00` and tries to send `80.00` (example 3):

```json
{ "traceId": "…",
  "timestamp": "2026-12-12T10:15:00Z",
  "error": {
    "status": "422",
    "code": "LDG2001",
    "category": "BUSINESS",
    "details": [
      { "target": "account:CUST:A:AVAILABLE",
        "violation": "WOULD_GO_BELOW_ZERO",
        "message": "The balance would go below zero." } ] } }
```

- `code`, `category`: from `ErrorCode.LDG2001`.
- `message` lives in `ValidationMessages.properties`.
- If two accounts would go below zero, `details` lists both.

## Acceptance criteria
- [ ] AC-2.9 A has `69.00`, example 3 (80.00 to B): `422 LDG2001`; **no** balance changed, **no** entry, **no** postings.
- [ ] Exactly `69.00` out of `69.00` is allowed (balance becomes `0.00`).
- [ ] The same account on two lines is checked by its **net** effect.
- [ ] A bank account with `allowNegative = true` may go below `0`.
- [ ] A test proves the rollback: count rows in `journal_entry` and `posting` before and after.
- [ ] Unit tests; each seen red once.

## For the developer
- Think: why is the check done after the lock and not before?
- Which exception rolls the transaction back? Prove it with the row count, not by trust.
