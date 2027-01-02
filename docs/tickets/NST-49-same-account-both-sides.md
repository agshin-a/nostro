# NST-49 · FR-2: refuse an entry with the same account on both sides

- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** open (the team decides)
- **Reviewer:** open
- **Depends on:** NST-13 (follow-up)
- **FRD:** FR-2, new rule BR-2.13, AC-2.16 to AC-2.21, new code `LDG1005` and violation `ON_BOTH_SIDES` (§8.3). Not in the FRD yet: they are added when Ramin agrees.
- **Jira:** https://aqsinaxmedli.atlassian.net/browse/NST-49

## Story
As the payment service, I want an entry with the same account on both sides refused, so that a bug on my side never writes lines that move no money.

## Business requirement
Money always moves from one account to another. An entry that takes money out of an account and puts the same money back into the same account moves nothing. It is almost always a bug at the caller: for example, the payment service put the same account in the "from" field and in the "to" field. Banking apps refuse this too: "You can't send money to the same account." The ledger must refuse it, so a customer's statement never shows lines that moved nothing.

Today such an entry passes every NST-13 check and is saved. This ticket refuses it before any database work, like the other NST-13 checks.

**Out of scope:** the accounts exist and the currency matches (NST-31), enough money (NST-32), saving and the `201` answer (NST-30).

## Rules
- **BR-2.13 An account is on one side of an entry only.** All its lines are `D`, or all its lines are `C`. Example: `D Anna 30.00 PLN, C Anna 30.00 PLN` → refused. Anna has the same balance after it; no money moved.
- **Several lines on the same side stay allowed.** Example: `D Anna 30.00 PLN` (transfer), `D Anna 1.00 PLN` (fee), `C Bob 30.00 PLN`, `C Fees 1.00 PLN` → accepted. Anna sees two clear lines on her statement: transfer 30.00 and fee 1.00.
- **One item per account.** This error is about the whole entry, not one field. If several accounts are on both sides, `details` has one item for each of them, in the order they first appear in the request.
- **Which error wins.** A field error from NST-13 (`400`) comes first, as today. Then this rule. Then the balance check: `D Anna 30.00 PLN, C Anna 29.00 PLN` → only this error, because the real bug is the wrong account.

## The request

`POST /api/v1/journal-entries`, the same request as NST-13. This rule reads only these two fields:

| Field | Required / Optional | Type | Rule |
|---|---|---|---|
| `postings[].account` | Required | text | An account code. The same code may be on several lines, but only on one side (BR-2.13) |
| `postings[].side` | Required | text | `D` or `C` |

Refused (Anna on both sides):

```json
{ "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000778", "effectiveDate": "2026-10-19",
  "postings": [
    { "account": "CUST:A:AVAILABLE", "side": "D", "amount": { "value": "30.00", "currency": "PLN" } },
    { "account": "CUST:A:AVAILABLE", "side": "C", "amount": { "value": "30.00", "currency": "PLN" } } ] }
```

Valid (Anna on two debit lines):

```json
{ "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000779", "effectiveDate": "2026-10-19",
  "postings": [
    { "account": "CUST:A:AVAILABLE",     "side": "D", "amount": { "value": "30.00", "currency": "PLN" } },
    { "account": "CUST:A:AVAILABLE",     "side": "D", "amount": { "value": "1.00",  "currency": "PLN" } },
    { "account": "CUST:B:AVAILABLE",     "side": "C", "amount": { "value": "30.00", "currency": "PLN" } },
    { "account": "BANK:INCOME:FEES:PLN", "side": "C", "amount": { "value": "1.00",  "currency": "PLN" } } ] }
```

## The answer

A valid request goes on exactly as today: to the database checks and the save in NST-15, NST-31, NST-32 and NST-30. Until NST-30 is merged, the answer is `204`.

## The errors

| Case | Result (code, then target / violation) |
|---|---|
| The same account on the D side and on the C side | `422 LDG1005`, `account:CUST:A:AVAILABLE` / `ON_BOTH_SIDES` |
| Two accounts on both sides | `422 LDG1005`, two items: `account:CUST:A:AVAILABLE` first, then `account:CUST:B:AVAILABLE`, both `ON_BOTH_SIDES` |
| The same account on both sides, and debits ≠ credits | `422 LDG1005` only, no `LDG1002` |
| The same account on both sides, and a field error (for example amount 0.00) | `400 NOS1000` as in NST-13 (field checks come first) |

Error response for the refused body above:

```json
{ "traceId": "…",
  "timestamp": "2027-01-02T10:15:00Z",
  "error": {
    "status": "422",
    "code": "LDG1005",
    "category": "VALIDATION",
    "details": [
      { "target": "account:CUST:A:AVAILABLE",
        "violation": "ON_BOTH_SIDES",
        "message": "The account is on both the debit and the credit side." } ] } }
```

## Acceptance criteria
- [ ] AC-2.16 GIVEN an entry `D CUST:A:AVAILABLE 30.00 PLN` and `C CUST:A:AVAILABLE 30.00 PLN` WHEN it is sent THEN the answer is `422 LDG1005` with one item, `account:CUST:A:AVAILABLE` / `ON_BOTH_SIDES` (no money would move).
- [ ] AC-2.17 GIVEN an entry `D CUST:A:AVAILABLE 30.00 PLN`, `D CUST:A:AVAILABLE 1.00 PLN`, `C CUST:B:AVAILABLE 30.00 PLN` and `C BANK:INCOME:FEES:PLN 1.00 PLN` WHEN it is sent THEN this rule does not refuse it: the answer is `204` today, `201` after NST-30 (several lines on the same side are allowed).
- [ ] AC-2.18 GIVEN an entry where Anna and Bob are both on both sides: `D CUST:A:AVAILABLE 30.00`, `C CUST:A:AVAILABLE 30.00`, `D CUST:B:AVAILABLE 10.00`, `C CUST:B:AVAILABLE 10.00` (all PLN) WHEN it is sent THEN the answer is `422 LDG1005` with two items: `account:CUST:A:AVAILABLE` first, then `account:CUST:B:AVAILABLE` (request order).
- [ ] AC-2.19 GIVEN an entry `D CUST:A:AVAILABLE 30.00 PLN` and `C CUST:A:AVAILABLE 29.00 PLN` WHEN it is sent THEN the answer is `422 LDG1005` only, not `LDG1002` (the wrong account is the real bug).
- [ ] AC-2.20 GIVEN an entry `D CUST:A:AVAILABLE 0.00 PLN` and `C CUST:A:AVAILABLE 30.00 PLN` WHEN it is sent THEN the answer is `400 NOS1000` as in NST-13 (field checks come first).
- [ ] AC-2.21 GIVEN any entry refused by this rule WHEN it is refused THEN nothing is saved and no SQL query runs at all.
- [ ] Tests: one unit test for each AC above in `JournalEntryPostingServiceTest`; each seen red once.

## Notes for the developer
- **Where:** `JournalEntryPostingService`, next to the balance check. Both rules need only the request. Run this check first, then the balance check.
- **New error code:** `LDG1005` in `ErrorCode`: name `SAME_ACCOUNT_BOTH_SIDES`, status `422`, category `VALIDATION` (the same family as `LDG1002`).
- **New violation:** `ON_BOTH_SIDES` in `Violations`. Its text goes only in `ValidationMessages.properties`: "The account is on both the debit and the credit side."
- **The answer:** a new exception like `DebitIsNotEqualToCreditException`, but it carries a list of targets, one per account. A new `@ExceptionHandler` in `GlobalExceptionHandler` builds one detail per target and answers with `errorAnswer(...)`.
- **Hint:** go through the postings once and remember the first side you saw for each account code. A code that comes again with the other side is on both sides. A plain loop and clear names (the simple-code rule).
- **Also in scope:** `TestData.posting(side, value, currency)` always uses `CUST:A:AVAILABLE`. So the old tests `debitIsNotEqualToCredit` and `differentCurrenciesThrowDebitNotEqualCredit` put Anna on both sides and will get the new error. Give the helper an account and make those tests use two accounts.
