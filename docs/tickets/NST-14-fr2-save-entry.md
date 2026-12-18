# NST-14 · FR-2: save the entry in one transaction (Stage B)

- **Old ID:** LED-014
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ➡ Split on 2026-12-12 into NST-30, NST-31, NST-32
- **Assignee:** Ramin (NST-30 to NST-32)
- **Priority:** Highest (the heart of the service)
- **Depends on:** NST-13, NST-9
- **FRD:** FR-2 Stage B, §4.2, §5 examples 1–3, §8.4.4

## Story
As the payment service, I want the ledger to write an entry, its postings and the new balances together, or not at all, so that no balance is ever wrong.

## Rules
- BR-2.8 all accounts exist; each posting's currency equals its account's currency.
- BR-2.9 no overdraft for accounts with allow negative = no.
- BR-2.10 all or nothing: entry, postings, idempotency key and balance changes in one transaction.
- BR-2.12 audit: created at (UTC) and created by.

## Acceptance criteria
- [ ] AC-2.1 example 1 (deposit 100.00): `201`; settlement 100.00, A 100.00.
- [ ] AC-2.2 example 2 (transfer 30.00 + fee 1.00): `201`; A 69.00, B 30.00, fees 1.00.
- [ ] AC-2.7 currency not equal to the account's: `422 CURRENCY_MISMATCH`.
- [ ] AC-2.8 unknown account: `422 ACCOUNT_NOT_FOUND`.
- [ ] AC-2.9 example 3 (80.00 with only 69.00): `422 INSUFFICIENT_FUNDS`; **no** balance changed, **no** row written.

## Notes for the developer
- Draw the steps on paper first (FRD §4.2). Mark the line where the transaction starts and ends.
- Think: which exception rolls back by default, and which does not?
- Concurrency is a separate ticket (NST-16), but design the lock order now.

## Split (2026-12-12)

This ticket was too big for one PR. Work on the children, not on this ticket.

| Ticket | What it does | Covers |
|---|---|---|
| NST-30 | Save the entry, postings and new balances in one transaction (good path) | BR-2.10, BR-2.12, AC-2.1, AC-2.2 |
| NST-31 | The accounts must exist and match the currency | BR-2.8, AC-2.7, AC-2.8 |
| NST-32 | No overdraft, and nothing is written | BR-2.9, AC-2.9 |

Order: 030, then 031, then 032. NST-14 is done when all three are done.
