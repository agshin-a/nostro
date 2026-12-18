# NST-19 · FR-6: account statement

- **Old ID:** LED-019
- **Epic:** E2 Balance and statement (FR-6)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-30 to NST-32, NST-37 (lab data)
- **FRD:** FR-6, §8.4.3, §9.2 (NFR-13, NFR-14)

## Story
As the account service, I want the postings of an account, newest first, in pages, so that I can show a statement.

## Rules
- BR-6.1 per posting: entry ID, business type, reference, side, amount, running balance.
- BR-6.2 newest first.
- BR-6.3 cursor paging: default 20, maximum 100.
- BR-6.4 optional date range. BR-6.5 empty account gives an empty list.

## Acceptance criteria
- [ ] AC-6.1 after example 2, A's statement has 2 lines, newest first, with running balance.
- [ ] AC-6.2 25 postings, page size 20: 20 lines and a cursor.
- [ ] AC-6.3 new postings arrive between pages: page 2 shows no repeats and no gaps.
- [ ] AC-6.4 new account: `200`, empty list.
- [ ] AC-6.5 page size 500: `400 VALIDATION_FAILED`.

## Notes for the developer
- Think: why does page 2 break with page numbers when new rows arrive, and why does a cursor not?
- Which column order gives a stable cursor? Which index supports it?

## Size and speed (FRD §9.2)

The statement is the biggest read in the bank: `posting` gets over a billion rows a year, and `BANK:INCOME:FEES:PLN` alone has millions.

- **Index:** `posting(account_id, created_at, position)` in a new migration. The columns come from NST-30.
- **Cursor = keyset:** "rows older than (`created_at`, `position`) of the last line seen". Never `OFFSET`: `OFFSET 100000` reads 100,000 rows and throws them away.
- The query reads one extra row only to know if a next page exists.

**Acceptance criteria**
- [ ] **AC-19.1** On the lab data (NST-37), `EXPLAIN ANALYZE` of the statement query shows an index scan on the new index, no `Seq Scan` on `posting`. The plan is in the PR.
- [ ] **AC-19.2** Page 1 and page 500 of the 1,000,000-posting bank account each take ≤ 100 ms (NFR-13).
- [ ] **AC-19.3** The lab seed script is updated for the new columns.

**Know this first:** an index is a sorted copy of some columns. With `(account_id, created_at, position)`, all postings of one account sit next to each other, already sorted by time. "The 21 newest before X" becomes: jump to X, read 21 rows, stop. The column **order** in the index is what makes this possible: try the other order in the lab and compare the plans.

## Incident drill 2: "salary-day outage" (Agshin)

Real banks learn this the hard way. You learn it on purpose, on your branch.

**The symptom (what support hears):** "Since 9:00 the app shows nothing. Not the history, and not even the balance."

**1. Build the incident.** Before the real solution, write the statement the naive way: page numbers with `OFFSET`, and **no** new index. Run it on the lab data. Keep it on the branch only; it is never merged.

**2. Make it salary day.** With the load tool from NST-37, send 100 users who open the statement of random accounts, and at the same time 50 users who only read balances (`GET /accounts/{code}`).

**3. Watch what fails.** Write down, in this order:
- the p95 time of the statement
- the p95 time and the errors of `GET balance`: a fast query that never changed
- the app log: look for the connection pool (HikariCP)

**4. Investigate like on call.** Use `pg_stat_statements` (which query has the most total time?), then `EXPLAIN ANALYZE` on it. Find the root cause yourself before you read the hint.

**5. Fix it.** The index and the keyset cursor from the section above.

**6. Prove it.** The same load test again. Put both runs side by side in the PR.

**7. Postmortem.** Write one page with `docs/team/Postmortem-Template.md`. Ramin reviews it, and you explain it to him in 10 minutes (teach-back).

**Acceptance criteria**
- [ ] **AC-19.4** The PR has the numbers of both runs (before and after): p95 of the statement and of `GET balance`, and the error count.
- [ ] **AC-19.5** The postmortem is in `docs/postmortems/` and names the root cause and why `GET balance` failed too.

> [!note]- Hint (open only after step 4)
> The slow statement queries keep their database connections for seconds. The pool has only a few (HikariCP's default is 10). When all of them are busy, every other request waits for a free one, and after a timeout it fails with `Connection is not available`. So one slow query took down a fast one. This is called a **cascading failure**.
