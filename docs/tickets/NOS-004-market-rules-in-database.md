# NOS-004 · Market rules in the database, with a start date

- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, LED-021)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NOS-003, LED-034
- **FRD:** FRD §1.5, NFR-11

## Business requirement

A limit changes: 10,000 becomes 15,000. This must not need a new deploy. But a limit changed without a code review is a risk, so every change needs a start date, a reason and an audit event.

## Rules
- Table `market_rule`: `market`, `rule_key`, `value`, `valid_from`, `created_by`. **Never updated.** A change is a new row with a later `valid_from`.
- The service reads the row that is valid **now** (or on a given date). Cache it (Caffeine) and refresh it.
- Every new row writes an audit event (LED-034 style).
- Two people for a change (four-eyes): a row is `PENDING` until a second person approves it.

## Acceptance criteria
- [ ] Limit `PL` changed with a new row: the new value applies from `valid_from`, the old one before it.
- [ ] The question "which limit applied on 3 March?" is answered from the table.
- [ ] A row cannot approve itself (same person).
- [ ] Every change writes an audit event.

## For the developer
- Why is a new row better than an `UPDATE`? (History.)
- Think: what does the cache do when a row becomes valid at midnight?
