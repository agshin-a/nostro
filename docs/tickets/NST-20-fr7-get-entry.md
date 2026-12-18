# NST-20 · FR-7: get one entry

- **Old ID:** LED-020
- **Epic:** E2 Balance and statement (FR-7)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-30 to NST-32, NST-37 (lab data)
- **FRD:** FR-7, §8.4.5, §9.2 (NFR-13, NFR-14)

## Story
As the payment service or back-office, I want to read an entry by ID, or all entries with one business reference, so that I can see what happened to a payment.

## Acceptance criteria
- [ ] AC-7.1 example 2 by ID: all 3 postings, type `TRANSFER_INTERNAL`, its reference.
- [ ] AC-7.2 entry #41 and its reversal #42: search by #41's reference returns both, each showing the link.
- [ ] AC-7.3 unknown ID: `404 ENTRY_NOT_FOUND`.

## Notes for the developer
- The business reference is not unique. What does that mean for the shape of the answer (one entry or a list)?

## Size and speed (FRD §9.2)

- **Indexes** in a new migration: `posting(journal_entry_id)` and `journal_entry(reference)`.
- **Trap:** `posting.journal_entry_id` is a foreign key, but PostgreSQL does **not** index foreign keys by itself. Without the index, "the postings of entry X" reads the whole `posting` table.
- **No N+1:** load an entry's postings with one query (or one query for all entries of a reference), never one query per entry.

**Acceptance criteria**
- [ ] **AC-20.1** On the lab data (NST-37), `EXPLAIN ANALYZE` of both queries (by id, by reference) shows index scans. The plans are in the PR.
- [ ] **AC-20.2** Get by id and get by reference each take ≤ 50 ms (NFR-13).
- [ ] **AC-20.3** Search by reference runs a fixed number of queries, whatever the number of entries found (check the SQL log).

## Incident drill 1: "the foreign-key trap" (Ramin)

**The symptom (what support hears):** "`payment-service` says: asking the ledger 'what did you post for transfer X?' takes 3 seconds, and our timeouts fire."

**1. Build the incident.** Write both queries (by id, by reference) **without** the new indexes. Run them on the lab data (NST-37). Measure the time.

**2. Investigate.** `EXPLAIN ANALYZE` on each query. Which table is read completely? Why, if `posting.journal_entry_id` is a foreign key?

**3. Fix it.** Add the indexes from the section above. Run again and compare.

**4. Postmortem.** One page with `docs/team/Postmortem-Template.md`. Agshin reviews it, and you explain it to him in 10 minutes (teach-back).

**Acceptance criteria**
- [ ] **AC-20.4** The PR shows the plan and time before and after, for both queries.
- [ ] **AC-20.5** The postmortem is in `docs/postmortems/` and answers: does PostgreSQL index a foreign key by itself?
