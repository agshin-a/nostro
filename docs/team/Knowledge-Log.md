# Knowledge log

What Agshin and Ramin learned that is worth keeping. Read it before a hard ticket. Add to it after every ticket.

## The rules

- **1 to 3 facts per ticket.** If you have none, write none.
- **Only facts that are useful beyond this ticket.** Spring, databases, testing, design. Not typos, not IDE tricks.
- **Max 4 lines per fact.** If you need more, it belongs in the ticket or the FRD.
- **Newest on top.**
- **You write your own facts.** The reviewer may add one question.

## The format

```
### NST-N · short topic · Name · date
**Fact:** one sentence.
**Why it matters:** one sentence (what goes wrong without it).
**Where:** class or file.
**Interview question:** the question this answers.
```

---

## Entries

### NST-30 · `@Transactional` does not lock what I read · Ramin · 2026-12-26
**Fact:** `@Transactional` means all or nothing. It does not stop two payments from reading the same balance. `SELECT ... FOR UPDATE` does.
**Why it matters:** both read 100, both write 60, and one change is lost (a lost update).
**Where:** `AccountRepository.findByCodesForUpdate` (in progress). More: `docs/discussions/2026-12-26-optimistic-and-pessimistic-locking.md`.
**Interview question:** "Does `@Transactional` alone prevent a lost update?"

### NST-30 · Choose the row lock by what you write · Ramin · 2026-12-26
**Fact:** read X and change X → `FOR UPDATE`. Read X and write Y → `FOR SHARE`. Only show X → no lock.
**Why it matters:** with `FOR SHARE` on a balance, two payments both get the lock and then wait for each other: a deadlock.
**Where:** the same discussion page, "Which row lock?".
**Interview question:** "When would you use `FOR SHARE` and not `FOR UPDATE`?"

### NST-30 · A request that waits for a lock keeps its connection · Ramin · 2026-12-26
**Fact:** the pool has 10 connections by default, and a waiting request does not give its connection back.
**Why it matters:** 1 payment holds the fee account, 9 wait, and then payments on other accounts wait too. Keep the transaction short.
**Where:** the default of HikariCP (we set no pool size). See NST-16, drill 3.
**Interview question:** "How can one locked row slow down requests that do not touch it?"

### NST-11 · Cache-Control for money · Agshin · 2026-12-08
**Fact:** `GET /accounts/{code}` answers with `Cache-Control: no-store`.
**Why it matters:** a proxy or browser must not keep an old balance. An old balance is a wrong balance.
**Where:** `LedgerAccountController`, `CacheControl.noStore()`.
**Interview question:** "Which HTTP header would you set on a response that shows a balance, and why?"

### NST-10 · A failed statement kills the transaction · Agshin · 2026-12-07
**Fact:** in PostgreSQL, after one failed statement (for example a duplicate key) the whole transaction is aborted.
**Why it matters:** "insert, catch `DuplicateKeyException`, then read" works without `@Transactional`, but breaks inside it. Use `ON CONFLICT` then.
**Where:** `AccountService.save`.
**Interview question:** "Why can you not catch a unique violation and carry on in the same transaction?"

### NST-10 · Test what the service sent, not what the stub answered · Agshin · 2026-12-07
**Fact:** use `ArgumentCaptor` to check the object the service passed to the repository. Do not only check the value the stub returned.
**Why it matters:** a test that only checks the stub's answer passes even when the service is wrong (a weak test).
**Where:** `AccountServiceTest`.
**Interview question:** "How do you know a unit test can really fail?" (Answer: the red check, break the code on purpose.)
