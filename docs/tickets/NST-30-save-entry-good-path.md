# NST-30 · Post an entry: save it in one transaction (good path)

- **Old ID:** LED-030
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Priority:** Highest (the heart of the service)
- **Depends on:** NST-13 (Agshin), NST-9
- **FRD:** FR-2 Stage B, §4.2, §5 examples 1 and 2, §8.4.4, §8.4.3 (decided table changes), §9.2
- **Part of:** NST-14 (split)

## Business requirement

Every deposit, transfer and fee in the bank is one **entry**: lines (postings) that say which account, debit or credit, how much. `payment-service` sends it. The ledger must write the entry, its postings and the **new balances** together, or not at all. A half-written entry would make every balance wrong.

This ticket does the **good path only**: a valid entry on existing accounts with enough money. The checks that refuse an entry are NST-31 and NST-32.

## Rules
- BR-2.10 all or nothing: the entry, its postings and all balance changes are saved in **one** transaction.
- BR-2.12 audit: every entry records `createdAt` (UTC) and `createdBy` (Phase 1: a fixed caller name, `system`).
- Money is a whole number inside (`"31.00"` becomes `3100`).
- A balance is changed **in the database** while the account rows are locked (`SELECT ... FOR UPDATE`). Never read it in Java, add, write back. Lock in the order of the account `code`, so two requests never deadlock.

## The request

`POST /api/v1/journal-entries` with the header `Idempotency-Key` (NST-12) and a body that passed NST-13:

```json
{ "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000777", "effectiveDate": "2026-10-19",
  "postings": [
    { "account": "CUST:A:AVAILABLE",     "side": "D", "amount": { "value": "31.00", "currency": "PLN" } },
    { "account": "CUST:B:AVAILABLE",     "side": "C", "amount": { "value": "30.00", "currency": "PLN" } },
    { "account": "BANK:INCOME:FEES:PLN", "side": "C", "amount": { "value": "1.00",  "currency": "PLN" } } ] }
```

## The answer: `201`

Header `Location: /api/v1/journal-entries/{entryId}`.

```json
{ "entryId": "…", "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000777",
  "postings": [ … ],
  "balances": [
    { "account": "CUST:A:AVAILABLE",     "balance": { "value": "69.00", "currency": "PLN" } },
    { "account": "CUST:B:AVAILABLE",     "balance": { "value": "30.00", "currency": "PLN" } },
    { "account": "BANK:INCOME:FEES:PLN", "balance": { "value": "1.00",  "currency": "PLN" } } ] }
```

- `balances` are the balances **after** the entry, one item per affected account.
- The NST-12 temporary `204` endpoint is replaced by this one.

## Acceptance criteria
- [ ] AC-2.1 example 1 (deposit 100.00): `201`; settlement 100.00, A 100.00.
- [ ] AC-2.2 example 2 (transfer 30.00 and fee 1.00): `201`; A 69.00, B 30.00, fees 1.00.
- [ ] The `201` has the `Location` header.
- [ ] `created_at` and `created_by` are saved.
- [ ] If the save fails in the middle (force it in a test), no entry, no posting and no balance change is left.
- [ ] Unit tests for the service; each seen red once.

## For the developer
- Draw the steps on paper first (FRD §4.2). Mark the line where the transaction starts and ends.
- Think: which exception rolls back by default, and which does not?
- Concurrency is NST-16, but design the lock order now.
- `POST /accounts` used insert-then-catch. Inside `@Transactional` that breaks in PostgreSQL (a failed statement aborts the transaction). Keep this in mind for the idempotency key (NST-15).

## Size and speed (FRD §9.2)

This ticket writes the postings, so it also adds the posting columns that later readers need. They must be filled **when the posting is written**. Adding them later would leave old rows empty.

New migration (the next free `V` number; old files never change):

| Column on `posting` | What it holds | Who reads it later |
|---|---|---|
| `position` | A number from a database sequence, growing with every posting | Statement order and cursor (NST-19) |
| `created_at` | A copy of the entry's `created_at` | Statement date filter (NST-19) |
| `balance_after` | The account's balance right after this posting | Statement "balance after" (NST-19) |

- These are **copies** (denormalization). They are safe because a posting never changes (FR-3).
- **Keep the lock short** (FRD §8.4.4): Stage A checks run before the transaction. Inside: lock, check, write, commit. Nothing else.
- No new index here. The read tickets add the indexes they need (FRD §9.2.3).
- **AC-30.1** The three columns are filled for every new posting; `balance_after` of the last posting of an account equals the account's stored balance.
