# Discussion: optimistic and pessimistic locking (2026-12-26)

Raised by Ramin while building NST-30. Written by Claude for Ramin and Agshin. We read NST-30, NST-16 and FRD §8.4.4 and §9.2.5, and tried the locks in a temporary PostgreSQL 17. This page says what we learned, what we recommend, and what is still open. Read it before you raise the same point again.

**In one line:** for account balances we recommend **pessimistic** locking with `SELECT ... FOR UPDATE`. The FRD and NST-30 already ask for it. This page explains why.

## The problem
A has 100. Two payments of 40 arrive together. Both read 100, both calculate 60, both write 60. A paid 80 but lost only 40. One change is gone (a **lost update**).

## Two ways to solve it
- **Pessimistic: lock first.** Payment 1 locks the row. Payment 2 waits, then reads 60 and writes 20.
- **Optimistic: check at the end.** Each row has a `version`. The save says `UPDATE ... WHERE code = 'A' AND version = 5`. 1 row changed: saved. 0 rows changed: somebody was faster, so read again and try again.

Conflicts are rare → optimistic. Conflicts happen often → pessimistic.

## Why pessimistic fits the ledger
- **Conflicts happen all the time.** Every payment with a fee changes the same row, `BANK:INCOME:FEES:PLN`.
- **BR-2.11:** 100 entries at the same moment must all be correct. With a lock they wait in a queue. With optimistic locking we must write the retry code.
- The `account` table has no `version` column.
- **The weak side:** a busy account makes a queue. FRD §9.2.5 has the plan: keep the lock short, measure, split the fee account only if needed.

## What others do
- [Envato `double_entry`](https://github.com/envato/double_entry) (a library): pessimistic. It locks the balance rows in sorted order.
- [Modern Treasury](https://moderntreasury.com/journal/designing-ledgers-with-optimistic-locking) (article from 2021): optimistic, with a `lock_version` for each ledger account.
- [TigerBeetle](https://docs.tigerbeetle.com/concepts/performance/) (a database only for ledgers): no row locks.

So real companies use both. We found no survey that counts them.

## Which row lock?
- I read X and **change X** → `FOR UPDATE` (exclusive). Example: the account balance.
- I read X and **write Y** → `FOR SHARE` (shared). Example: read that a customer is ACTIVE, then save a new card. Nobody may block the customer in between.
- I **only show** X → no lock. Example: `GET /accounts/{code}`.

## What is easy to get wrong
1. **`@Transactional` does not lock what I read.** It means all or nothing. Two payments can still read the same balance.
2. **The lock is on the row, not on the Java method.** Other requests can call `findByCode` at any time. A normal `SELECT` does not wait. Until the commit it sees the old balance.
3. **The version check must be inside the `UPDATE`.** An `if (version == 5)` in Java is not safe: two threads can both pass it.
4. **Optimistic locking also waits a little.** Every `UPDATE` locks its row until the commit.
5. **A waiting request keeps its database connection.** The pool has 10 by default. If 1 payment holds the fee account and 9 wait, payments on other accounts wait too.

## What we tried
Claude ran these in temporary databases. The scripts are not in the repository.
- **Optimistic, 40 connections at the same moment, 20 rounds:** always exactly 1 changed the row, 39 changed 0 rows.
- **Two payments of 40 on a balance of 100:** `FOR UPDATE` → both succeed, 20 left. `FOR SHARE` → deadlock, PostgreSQL cancelled one payment.
- **Where the lock lives:** in the row itself (`xmax` = the number of the transaction that locked it). The waiting requests are visible in `pg_locks` and `pg_stat_activity`.
- **The card example:** without a lock, a blocked customer had an active card. With `FOR SHARE`, the block waited and then covered the new card.

## What this means for NST-30
- Two methods in `AccountRepository`: `findByCode` (no lock, for `GET`) and `findByCodesForUpdate` (locks, sorted by `code`).
- The service method needs `@Transactional`. Without it, the lock ends right after the `SELECT`.
- The database adds the change to the balance. Java does not write a calculated balance back (a rule of NST-30).

## Open questions
1. **The ADR (NST-16).** The ticket asks us to pick one and write the reason. Do we agree on pessimistic?
2. **`FOR UPDATE` or `FOR NO KEY UPDATE`?** Both gave the right balance. `FOR NO KEY UPDATE` is weaker: another request can insert a row that points to the locked account without waiting. With `FOR UPDATE`, that insert waited. For NST-30 the difference is small, so we follow the ticket: `FOR UPDATE`.
3. **How long may a payment wait for a lock?** PostgreSQL has no limit by default (`lock_timeout = 0`). The FRD does not say. Should a payment give up after some seconds?
4. **FRD §8.4.4 says that in a deadlock each request waits "forever".** PostgreSQL finds a deadlock after about 1 second and cancels one of the two. The rule stays the same (lock in `code` order), only the word is not exact.
