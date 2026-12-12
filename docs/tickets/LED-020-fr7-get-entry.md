# LED-020 · FR-7: get one entry

- **Epic:** E2 Balance and statement (FR-7)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** LED-030 to LED-032
- **FRD:** FR-7, §8.4.5

## Story
As the payment service or back-office, I want to read an entry by ID, or all entries with one business reference, so that I can see what happened to a payment.

## Acceptance criteria
- [ ] AC-7.1 example 2 by ID: all 3 postings, type `TRANSFER_INTERNAL`, its reference.
- [ ] AC-7.2 entry #41 and its reversal #42: search by #41's reference returns both, each showing the link.
- [ ] AC-7.3 unknown ID: `404 ENTRY_NOT_FOUND`.

## Notes for the developer
- The business reference is not unique. What does that mean for the shape of the answer (one entry or a list)?
