# LED-030 · Post an entry: save it in one transaction (good path)

- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Priority:** Highest (the heart of the service)
- **Depends on:** LED-013 (Agshin), LED-009
- **FRD:** FR-2 Stage B, §4.2, §5 examples 1 and 2, §8.4.4
- **Part of:** LED-014 (split)

## Business requirement

Every deposit, transfer and fee in the bank is one **entry**: lines (postings) that say which account, debit or credit, how much. `payment-service` sends it. The ledger must write the entry, its postings and the **new balances** together, or not at all. A half-written entry would make every balance wrong.

This ticket does the **good path only**: a valid entry on existing accounts with enough money. The checks that refuse an entry are LED-031 and LED-032.

## Rules
- BR-2.10 all or nothing: the entry, its postings and all balance changes are saved in **one** transaction.
- BR-2.12 audit: every entry records `createdAt` (UTC) and `createdBy` (Phase 1: a fixed caller name, `system`).
- Money is a whole number inside (`"31.00"` becomes `3100`).
- A balance is changed **in the database** while the account rows are locked (`SELECT ... FOR UPDATE`). Never read it in Java, add, write back. Lock in the order of the account `code`, so two requests never deadlock.

## The request

`POST /api/v1/journal-entries` with the header `Idempotency-Key` (LED-012) and a body that passed LED-013:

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
- The LED-012 temporary `204` endpoint is replaced by this one.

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
- Concurrency is LED-016, but design the lock order now.
- `POST /accounts` used insert-then-catch. Inside `@Transactional` that breaks in PostgreSQL (a failed statement aborts the transaction). Keep this in mind for the idempotency key (LED-015).
