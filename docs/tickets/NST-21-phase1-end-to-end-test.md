# NST-21 · Phase 1 proof: examples 1–3 and the definition of done

- **Old ID:** LED-021
- **Epic:** E4 Safety
- **Type:** Task
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-10, NST-11, NST-30 to NST-32 and NST-15 to NST-20
- **FRD:** §11, NFR-7, §5

## Story
As the owner, I want one test run that proves Phase 1 matches the FRD, so that I can close Phase 1 with confidence.

## Acceptance criteria
- [ ] Examples 1–3 run as one integration test (real Postgres, Testcontainers) and give the balances in the §5 table.
- [ ] Every AC-1.x to AC-7.x has at least one test.
- [ ] AC-5.3: the stored balance equals the sum of postings for every account.
- [ ] Every box in FRD §11 is ticked, including item 9: every Phase 1 query in FRD §9.2.3 is proven on lab data.
- [ ] ADR for the ledger design is written (T24).

## Notes for the developer
- Tick the boxes in FRD §11 yourself. Mentor reviews.
