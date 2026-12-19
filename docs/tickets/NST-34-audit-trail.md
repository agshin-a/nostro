# NST-34 · Audit trail with a hash chain

- **Old ID:** LED-034
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-21, NST-33
- **FRD:** FR-13, FR-9 (item 4), NFR-5, NFR-8

## Business requirement

The regulator asks: who changed this, and when? Entries already answer it for money. Everything else (an account created, a market profile changed) needs its own record. A record that can be edited is worth nothing, so a changed record must show.

## Rules
- Table `audit_event`: id, `occurred_at` (UTC), actor, action, target, old value, new value, `trace_id`, `previous_hash`, `hash`.
- **Append-only:** the app's database user has no `UPDATE` and no `DELETE` (like BR-3.2). Prove it with a test.
- **Hash chain:** `hash` = hash of the event fields plus `previous_hash`.
- Saved **in the same transaction** as the change. A rollback leaves no event (BR-13.5).
- No names, no IBANs (BR-13.6).
- The nightly check (FR-9) verifies the chain. The archive with a lock is a later ticket.

## Acceptance criteria
- [ ] AC-13.1 creating an account writes one `ACCOUNT_CREATED` event with the `traceId`.
- [ ] AC-13.2 `UPDATE` and `DELETE` on `audit_event` are rejected by the database.
- [ ] AC-13.3 one row changed by hand: the chain check fails and names the event.
- [ ] AC-13.4 a failed change leaves no event.
- [ ] AC-13.5 no name and no IBAN in any event.

## For the developer
- Two requests may write events at the same moment. Think: how do you keep the chain in a single line? (Lock, or a sequence per chain.)
- Do not mix this with the application log and with `LedgerEntryPosted`.
