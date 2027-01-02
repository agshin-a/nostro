# NST-38 · Shared error library for all Nostro services

- **Old ID:** NOS-001
- **Epic:** Cross-service
- **Type:** Task
- **Status:** ⏸ Parked (start when the second service exists)
- **Assignee:** Agshin
- **Depends on:** NST-6 (the common error code must exist first, in its own package)

## Story
As a Nostro developer, I want the common error shape and the common `NOS` codes in one shared library, so that every service answers errors in the same way and a change is made once.

## Why parked
With one service we cannot yet see what is really common. A library needs a home (a third Maven project or GitHub Packages) and a version that every service must update to. Decided on 2026-11-05.

## Scope
- In: the error records, the common `NOS` codes, the error handler for the web errors every service has; how services add it.
- Candidate (2026-12-22): the money checks every money service must do the same way. First one: `isDecimalsMatchingCurrency` from `AmountDto` (NST-13), because `payment-service` must refuse `"12.345"` PLN exactly like the ledger. See ADR-011 (proposed).
- Out: ledger-only codes (`LDG...`); they stay in `ledger-service`.

## Acceptance criteria
- [ ] The second service gets the same common errors without copying classes.
- [ ] The common code is moved out of `ledger-service`, not rewritten.
- [ ] A change to a common code needs one edit and one version.

## Notes for the developer
- NST-6 keeps the common error code in its own package that imports nothing from the ledger, so this ticket is a move.
- Questions then: Maven multi-module or GitHub Packages? How do we stop services from running different versions?
