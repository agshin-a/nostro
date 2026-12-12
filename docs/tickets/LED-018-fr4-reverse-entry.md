# LED-018 · FR-4: reverse an entry

- **Epic:** E5 Reversal (FR-4)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** LED-015, LED-016
- **FRD:** FR-4, §8.4.6, example 6, mentor context §4 ("reverse once", `V5`)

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
- A `V5` migration enforces "reverse once" in the database (a unique value on `reversed_entry_id`). Why the database and not only Java?
- Before coding: do FRD §13 step 1 on paper (the reversal of example 2, 3 lines).
