# NST-35 · Inter-cell accounts and the two entries of a cross-market transfer

- **Old ID:** LED-035
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-30 to NST-32, NST-33
- **FRD:** FR-12 (BR-12.4, BR-12.6, BR-12.7, BR-12.12), Example 7

## Business requirement

A customer in one market pays a customer in another. There are two ledgers, so there are two entries, one in each. Each cell needs an account that records the position against the other market. This ticket proves the ledger can do it with its normal tools.

## Rules
- Account `BANK:INTERCELL:{MARKET}:{CURRENCY}`: type `ASSET`, allow negative = yes (a `BANK:` account, so BR-1.7 allows it). Created at setup, like every `BANK:` account (A4).
- The entries are normal FR-2 entries with the same business reference and different idempotency keys.
- One currency on both sides (BR-12.12).
- No new endpoint. The ledger does not know the other cell exists.

## Acceptance criteria
- [ ] AC-12.1 Example 7 on two ledger instances: DE: A 0.00, intercell FR −100.00. FR: B 100.00, intercell DE +100.00.
- [ ] AC-12.3 the FR cell refuses (`LDG3001`): the DE entry is reversed, A has 100.00 again, both DE entries stay visible.
- [ ] AC-12.7 the two inter-cell positions add up to 0.
- [ ] Each entry is balanced and saved alone. A test shows no single transaction touches both databases.

## For the developer
- Why must this never be one database transaction? (FRD §12, question 7.)
- This ticket is mostly tests on top of NST-30 to NST-32.
