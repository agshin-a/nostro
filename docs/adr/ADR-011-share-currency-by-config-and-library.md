# ADR-011: Share currency data by config and money code by a library, not by a runtime service

- **Status:** Proposed
- **Date:** 2026-12-22
- **Decided by:** (filled when Accepted)

## Problem

Many Nostro services will work with money: `ledger-service`, `account-service`, `payment-service`, `card-service`, `reporting-service`, and the Node.js services that show amounts. They need two things:

1. **The currency itself:** its ISO 4217 code and its decimals (PLN has 2, JPY 0, BHD 3).
2. **The market's list:** which currencies this market offers (FRD BR-1.4).

Real case: `payment-service` must refuse `"12.345"` PLN with exactly the same rule as the ledger (`isDecimalsMatchingCurrency` in `AmountDto`, NST-13). If each service writes its own rule, one day they disagree, and the same payment is accepted in one service and refused in the other.

## Options

1. **A shared runtime service** (`currency-service`), called on every request.
   - \+ one place for everything.
   - − every money service stops when it is down or slow (two services up 99.9% each are up together only about 99.8%); one extra network call per request; all of this for data that changes about once a year.
2. **Each service keeps its own copy** of the list and the rules.
   - \+ no coupling between services.
   - − the copies drift apart; one change must be made in every service.
3. **Share the data by config, and the code by a library.**
   - The currency itself: the language's built-in ISO list (`java.util.Currency` in Java, `Intl.NumberFormat` in Node.js). Nothing to share.
   - The market's list: one market profile per cell (NST-33), read at startup by every service of that cell. On k3s: one ConfigMap per cell.
   - Money rules that must be identical (decimals check, amount parsing, the error format): a shared Java library (NST-38), added as a dependency and running inside each service.
   - \+ one source of truth, no runtime dependency; the config part works for Java and Node.js.
   - − every Java service must keep the library version up to date; Node.js services can't use the Java library and keep their few checks themselves, tested with the same examples.

## Fit check

- **Product:** currencies change rarely, so a change can wait for a restart. Fits.
- **Team:** two developers. A runtime service is one more thing to run and watch; option 3 adds nothing to run.
- **Cost:** no extra server.
- **Phase:** today only `ledger-service` exists. The library starts with the second Java service (NST-38); the ConfigMap when we reach k3s.

## Decision

Option 3 (proposed). Data that changes rarely is never fetched from another service at request time: it is read at startup and kept in memory. Limits that change often are a different case: a table with `valid_from` and a Caffeine cache (NST-41).

## Costs

\+ one source of truth for the market's list and for the money rules
\+ no service stops because another one is down
− library versions must be kept in step (NST-38 decides how)
− a list change needs a restart of the cell's services (fine for currencies)

## Related

FRD BR-1.4, FR-12 · `docs/discussions/2026-12-13-multi-market-design.md` (idea 3) · NST-29, NST-33, NST-38, NST-41
