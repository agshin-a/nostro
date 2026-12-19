# NST-17 · FR-3: the database refuses to change history

- **Old ID:** LED-017
- **Epic:** E4 Safety (FR-3)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-30 to NST-32
- **FRD:** FR-3, BR-3.1 to BR-3.4

## Story
As an auditor, I want entries and postings to be impossible to change, even by the service's own database user, so that history can be trusted.

## Acceptance criteria
- [ ] AC-3.1 the API offers no way to change or delete an entry (`405` or `404`).
- [ ] AC-3.2 as the app's database user, `UPDATE` or `DELETE` on entry or posting fails.
- [ ] The stored account balance may still change (BR-3.4).

## Notes for the developer
- The app should connect as a user with fewer rights than the one that runs Flyway. Why?
- This needs a new migration (a new `V` number). Do not edit old files.
