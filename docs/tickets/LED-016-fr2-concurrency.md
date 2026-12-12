# LED-016 · FR-2: parallel requests are safe

- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** LED-030 to LED-032
- **FRD:** BR-2.11, NFR-3, example 5, §12 question 2

## Story
As the bank, I want parallel payments on the same account to give the right result every time, so that a customer cannot spend the same money twice.

## Acceptance criteria
- [ ] AC-2.12 A has 69.00; two parallel requests of 40.00: exactly one succeeds, one gets `INSUFFICIENT_FUNDS`.
- [ ] AC-2.13 A has 1,000.00, B 0; 100 parallel transfers of 1.00: all succeed, A 900.00, B 100.00.
- [ ] The 100-thread test passes on **every** run (run it 20 times).
- [ ] No deadlock when two transfers go in opposite directions (A to B and B to A).

## Notes for the developer
- Read about `SELECT ... FOR UPDATE` and optimistic locking. Pick one and write the reason in an ADR.
- Hint: what order do you lock the accounts in, and why does the order matter?
- Needs a real Postgres in the test (Testcontainers). An in-memory database proves nothing here.
