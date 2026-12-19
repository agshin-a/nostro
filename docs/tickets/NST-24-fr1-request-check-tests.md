# NST-24 · FR-1: automated tests for the create-account request checks

- **Old ID:** LED-024
- **Epic:** E1 Accounts (FR-1)
- **Type:** Task
- **Status:** ➡ Split on 2026-12-11 (work is done in NST-25 to NST-29)
- **Assignee:** Agshin and Ramin (see the children)
- **Depends on:** NST-8 (merged, PR #3)
- **FRD:** FR-1 (BR-1.1, BR-1.4, BR-1.7, AC-1.4 to AC-1.7), §8.3 (the violation list and its messages)

## Business requirement

A bad create-account request must **never** reach the database. A wrong account in the ledger is a wrong account in the bank, and accounts are never deleted (BR-1.8). So the checks at the door are a business promise, not a nice extra.

The promise must stay true when the code changes. A test is the only thing that tells us the day somebody breaks it. Without tests, a small change (a new annotation, a new handler) can quietly turn a clean `400` into a `500`, or let a bad request through. We found two such crashes by hand on 2026-11-17, so the risk is real.

## Story

As the developer, I want automated tests for every check of `POST /api/v1/accounts`, so that a later change cannot break the promise without a red build.

## The split

This ticket grew too big for one person, so the work moved to five tickets. Details and acceptance criteria live in them, not here.

| Ticket | What | Order | Assignee |
|---|---|---|---|
| NST-25 | Unit tests for the three checks (`CurrencyValidator`, `ValidEnumValidator`, BR-1.7) | 1, can start now | Agshin |
| NST-26 | Component tests: each bad request gets the right `400` | 2 | Ramin |
| NST-27 | Component tests: `201`, `200`, `409`, `404` and the header | 3, after NST-26 | Agshin |
| NST-28 | Fix the two bugs the tests find (wrong violation wins, `@Size` text leaks) | 4, after NST-26 | Ramin |
| NST-29 | Only supported currencies (Agshin chooses the list first) | 5 | Agshin |

## Scope

- **In:** unit tests and component tests **inside `ledger-service`** (JUnit, Mockito, Spring tests).
- **Out of scope:** the end-to-end automation with Selenium, REST Assured and TestNG. It will be a separate application, built after the ledger service is finished.

## Done when
NST-25 to NST-28 are ✅. NST-29 may stay open while Agshin decides the list.
