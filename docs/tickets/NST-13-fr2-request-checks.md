# NST-13 · FR-2: check the entry request (Stage A)

- **Old ID:** LED-013
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-12
- **FRD:** FR-2 Stage A, §8.4.4

## Story
As the payment service, I want a broken entry refused before any database work, so that the ledger spends no time on bad requests.

## Rules
- BR-2.1 at least 2 postings.
- BR-2.2 every amount greater than 0; direction comes from the side.
- BR-2.3 amount has exactly the currency's decimals.
- BR-2.4 balanced per currency (debits = credits).
- BR-2.5 business type is allowed; `REVERSAL` is not.
- BR-2.6 effective date not in the future.

## Acceptance criteria
- [ ] AC-2.3 one posting: `400 VALIDATION_FAILED`.
- [ ] AC-2.4 amount `0.00` or `-5.00`: `400`.
- [ ] AC-2.5 `"12.345"` in PLN: `400`.
- [ ] AC-2.6 D 3000, C 2900: `422 UNBALANCED_ENTRY`.
- [ ] AC-2.14 type `REVERSAL`: `400`.
- [ ] AC-2.15 date tomorrow: `400`.
- [ ] Nothing is saved on any of these.

## Notes for the developer
- Mentor will ask first: which of these need the database, and which need only the request? Only Stage A belongs here.
- Money in the request is a string. Converting it to minor units is a small trap: say why `double` is forbidden (NFR-2).
