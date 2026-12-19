# NST-15 · FR-2: same key twice moves money once

- **Old ID:** LED-015
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-30 to NST-32
- **FRD:** BR-2.7, §2.9, example 4, `idempotency_key` table (V4), A3, §9.2.6

## Story
As the payment service, I want to resend a request after a lost answer and get the first answer back, so that the customer is never charged twice.

## Rules
- BR-2.7 same key + same content: return the original answer. Same key + different content: error.

## Acceptance criteria
- [ ] AC-2.10 example 2 posted with `pay-002`, same request again: `200`, the same entry, balances unchanged.
- [ ] AC-2.11 same key, amount 40.00 instead: `422 IDEMPOTENCY_KEY_REUSED` (check the exact name in FRD §8.3).
- [ ] The key row is saved in the same transaction as the entry.

## Notes for the developer
- Question to answer: how do you compare "same content"? (Think about field order in JSON, and the `request_content` JSONB column.)
- Two retries at the same moment must not both create an entry. What in the database stops this?

## Size and speed (FRD §9.2)

Keys are about 30 GB a month at full size, and they are deleted after 35 days (A3, Phase 2 job). The job needs to know each key's age, and old rows cannot get it later.

- New migration: `idempotency_key.created_at` (timestamptz, not null), filled when the key is saved.
- No index on it yet: the clean-up job (Phase 2) adds it, together with the query that uses it.
- **AC-15.1** Every saved key has `created_at`.
