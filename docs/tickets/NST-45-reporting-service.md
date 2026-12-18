# NST-45 · `reporting-service`: one regulator report from events

- **Old ID:** NOS-008
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-21, FR-10 (events, Kafka), NST-43
- **FRD:** FR-10 (BR-10.4), FRD §1.5

## Business requirement

Each regulator wants its own report. The reporting service reads the ledger's events and builds the report of its market. It never calls the ledger and never reads its database.

## Rules
- Consumes `LedgerEntryPosted` from its own cell (BR-10.4). Events may arrive twice (BR-10.3), so the consumer must be idempotent.
- One **adapter per regulator** (an interface `RegulatorReport`, one class per market).
- First report: a simple daily file of the entries of the day (the format is a placeholder, fixed with the owner).
- No personal data in the file beyond IDs.

## Acceptance criteria
- [ ] The same event twice gives one line in the report.
- [ ] The report of PL has only PL events.
- [ ] A new market is a new adapter, with no change in the consumer.

## For the developer
- This depends on Kafka and the outbox (FR-10), which are not built yet. Keep this ticket for after them.
