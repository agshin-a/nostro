# Decision: Nostro for several markets

- **Date:** 2026-12-13
- **Decided by:** Agshin (asked to design for several countries, not only Poland)
- **Written into:** FRD v2.0 (§1.5, §4.4, Example 7, FR-12, FR-13, NFR-9 to NFR-12)
- **Tickets:** epic E6 (LED-033 to LED-035, NOS-003 to NOS-009). They start **after Phase 1** (LED-021).

## The idea in one line

The core (ledger, accounts, payments) knows **no country**. Country rules and data location live in a **market profile**, in a **compliance side**, and in **one cell per market**.

## Six ideas, and what we decided

| # | Idea | Decision | Where in Nostro |
|---|---|---|---|
| 1 | Core plus country modules | **Yes.** The core has no `if` on the country. | FRD §1.5, NFR-10 |
| 2 | Strategy pattern per country | **Yes**, only in compliance, only where the **logic** differs. A different limit is data, not a class. | NOS-003 |
| 3 | Rules in configuration | **Yes**, two levels: static in YAML (currencies), dated rows in a table (limits). A change is audited. | LED-033, NOS-004 |
| 4 | Separate KYC, compliance, reporting services | **Yes, later, one by one.** KYC through a vendor adapter with a stub. | NOS-003, NOS-005, NOS-008 |
| 5 | Data residency | **Yes.** One cell (services plus own database) per market. | FR-12, NOS-006, NOS-007 |
| 6 | Audit log | **Yes**, for every service, append-only with a hash chain. | FR-13, LED-034 |

## Options we looked at and did not choose

- **A module per country inside one service.** Every country change means a new deploy of the core. Mixed data in one database breaks residency.
- **One database sharded by hash.** It spreads load, but it does not keep a country's data in its country.
- **One database partitioned by market.** Good Postgres practice, but the data is still on one server. It is not real residency. We may use it inside a cell for another reason.
- **The client sends the market.** A client could pick the easiest rules. The market comes from the customer's contract (home market).

## The hard part: a transfer between two markets

Two cells means two ledgers, so **never one database transaction** (BR-12.7). A sends 100.00 EUR (DE) to B (FR):
1. Cell DE: debit A, credit `BANK:INTERCELL:FR:EUR`.
2. Cell FR: debit `BANK:INTERCELL:DE:EUR`, credit B.
3. If cell FR **refuses** (for example B's account does not exist), the caller reverses step 1 (a **saga**).
4. If cell FR only **times out**, the caller does **not** reverse. It retries with the same key until the answer is final. Reversing after a timeout could create money (BR-12.8).

The two inter-cell positions are settled later (CR-4). Different currencies need FX (CR-2), so v1 is one currency.

## What stays unchanged in Phase 1

- Phase 1 runs **one cell**. No gateway, no second database.
- `ledger-service` code gets only one change before E6: the currency list from configuration (LED-029).

## Traps we noted

- **Market is not currency.** EUR is used in many markets.
- **The market is never a field of a request.** The gateway already chose the cell, using a market directory (customer id → market only).
- **The market's currency list controls new accounts only.** Entries on existing accounts are not checked against it.
- **A timeout is not a "no".** Never undo a cross-cell step on a timeout.
- **A config change skips code review.** It needs a start date and an audit event.
- **Removing a currency** must not break accounts that use it.
- **Audit event, domain event and application log are three different things.**
- **Retention differs by market**, and privacy law limits it too.

## Open points

Which markets first, which regions, how often cells settle, retention per market. They are in FRD §10.3.
