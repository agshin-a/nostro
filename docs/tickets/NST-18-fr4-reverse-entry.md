# NST-18 · FR-4: reverse an entry

- **Old ID:** LED-018
- **Epic:** E5 Reversal (FR-4)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-15, NST-16
- **FRD:** FR-4, §8.4.6, example 6, §9.2.3 (unique index on `reversed_entry_id`)

## Story
As back-office, I want to undo a wrong entry by a new entry that does the opposite, so that history stays and the balances become right.

## Rules
- BR-4.1 the ledger builds the reversal (same accounts, sides swapped). The caller sends only a reason.
- BR-4.2 it keeps the original's business reference.
- BR-4.3 only once. BR-4.4 a reversal cannot be reversed.
- BR-4.5 the overdraft rule still applies.
- BR-4.7 both entries show the link.

## Acceptance criteria
- [ ] AC-4.1 reversal of #41 with a reason: new entry, balances back.
- [ ] AC-4.2 second reversal with a new key: `409 ALREADY_REVERSED`.
- [ ] AC-4.3 same request, same key: `200`, same reversal.
- [ ] AC-4.4 reverse a reversal: `422 REVERSAL_NOT_ALLOWED`.
- [ ] AC-4.5 customer already spent the money: `422 INSUFFICIENT_FUNDS`.
- [ ] AC-4.6 unknown entry: `404 ENTRY_NOT_FOUND`.
- [ ] AC-4.7 no reason: `400 VALIDATION_FAILED`.

## Notes for the developer
- A new migration adds a **unique** index on `journal_entry(reversed_entry_id)` (FRD §9.2.3). It does two jobs: it makes "reversed by #42" a fast lookup, and the database itself refuses a second reversal (BR-4.3). Why the database and not only Java?
- Prove the lookup with `EXPLAIN ANALYZE` on the lab data (NST-37), plan in the PR.
- Before coding: do FRD §13 step 1 on paper (the reversal of example 2, 3 lines).
