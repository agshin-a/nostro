# NST-33 · Market profile: one build, one profile per market

- **Old ID:** LED-033
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-29, NST-21
- **FRD:** FR-12 (BR-12.3, BR-12.5), FR-1 (BR-1.4)

## Business requirement

Nostro opens a new country. The ledger code must stay the same. Only a **market profile** changes: the market code and the list of supported currencies. Today the list is one list for everybody (NST-29). After this ticket, each cell has its own profile.

## Rules
- A profile is a Spring profile with its own file, for example `application-pl.yml` and `application-de.yml`.
- It holds: `nostro.market.code` (`PL`) and `nostro.market.currencies` (the list of BR-1.4).
- The code reads the profile only through one `@ConfigurationProperties` class. No `if` on the market anywhere.
- The market is **not** a field of any request (BR-12.5).
- The events of FR-10 will carry `marketCode` (BR-10.4); only the property is prepared here.

## Acceptance criteria
- [ ] AC-12.4 the same build starts with `pl` and with `de`. The FR-1 tests give the same results, except for the supported currencies.
- [ ] AC-12.5 the profile `de` without `JPY`: creating a `JPY` account gives `400 LDG1001`.
- [ ] A search in the code finds no string `"PL"` or `"DE"` outside the profile files and tests.
- [ ] Unit tests; each seen red once.

## For the developer
- Think: why is a profile better than `if (market.equals("DE"))`? Say it in your own words.
- What happens to accounts that already use a currency that is removed from the list? (They must keep working.)
