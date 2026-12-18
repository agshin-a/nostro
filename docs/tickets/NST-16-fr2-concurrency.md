# NST-16 · FR-2: parallel requests are safe

- **Old ID:** LED-016
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-30 to NST-32, NST-37 (lab and load tool)
- **FRD:** BR-2.11, NFR-3, example 5, §12 question 2, §9.2.5 (hot accounts)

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

## Size and speed (FRD §9.2.5)

Example 2 books a fee on `BANK:INCOME:FEES:PLN`. At full size almost every entry does that, so every entry waits for the lock of that one row: a **hot account**.

- [ ] **AC-16.1** A load test posts entries with a fee at 200 per second for one minute and reports: how many succeeded, p95 time per entry, and how long entries waited for a lock (PostgreSQL shows lock waits in `pg_stat_activity`).
- [ ] **AC-16.2** The numbers go into the PR and into FRD §9.2.5 as the first measurement. No split is built here: the split is a change request, only if the numbers break NFR-13.

## Incident drill 3: "payments queue behind one row" (Ramin)

**The symptom (what support hears):** "On salary day, payments take 5 seconds. Payments **without** a fee are fast."

**1. Build the incident.** With the load tool from NST-37, post entries at 200 per second for one minute: half of them with a fee on `BANK:INCOME:FEES:PLN`, half without.

**2. Investigate.** Compare the p95 of both halves. While the test runs, look in `pg_stat_activity`: which requests are waiting, and for what?

**3. Root cause.** Write it in one sentence. Then answer: why does a faster database not fix it?

**4. Fix, small first.** Make the lock time shorter (FRD §8.4.4: nothing slow inside the transaction). Measure again. The split of the account is **not** built here; it is a change request only if the numbers still break NFR-13 (FRD §9.2.5).

**5. Postmortem.** One page with `docs/team/Postmortem-Template.md`. Agshin reviews it, and you explain it to him in 10 minutes (teach-back).

**Acceptance criteria**
- [ ] **AC-16.3** The PR has the p95 of both halves, before and after the small fix.
- [ ] **AC-16.4** The postmortem is in `docs/postmortems/` and says whether the split (FRD §9.2.5) is needed, with the number that decides it.
