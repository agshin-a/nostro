# LED-019 · FR-6: account statement

- **Epic:** E2 Balance and statement (FR-6)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** LED-030 to LED-032
- **FRD:** FR-6, §8.4.3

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
