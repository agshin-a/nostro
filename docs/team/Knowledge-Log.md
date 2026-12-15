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
### LED-NNN · short topic · Name · date
**Fact:** one sentence.
**Why it matters:** one sentence (what goes wrong without it).
**Where:** class or file.
**Interview question:** the question this answers.
```

---

## Entries

### LED-011 · Cache-Control for money · Agshin · 2026-12-08
**Fact:** `GET /accounts/{code}` answers with `Cache-Control: no-store`.
**Why it matters:** a proxy or browser must not keep an old balance. An old balance is a wrong balance.
**Where:** `LedgerAccountController`, `CacheControl.noStore()`.
**Interview question:** "Which HTTP header would you set on a response that shows a balance, and why?"

### LED-010 · A failed statement kills the transaction · Agshin · 2026-12-07
**Fact:** in PostgreSQL, after one failed statement (for example a duplicate key) the whole transaction is aborted.
**Why it matters:** "insert, catch `DuplicateKeyException`, then read" works without `@Transactional`, but breaks inside it. Use `ON CONFLICT` then.
**Where:** `AccountService.save`.
**Interview question:** "Why can you not catch a unique violation and carry on in the same transaction?"

### LED-010 · Test what the service sent, not what the stub answered · Agshin · 2026-12-07
**Fact:** use `ArgumentCaptor` to check the object the service passed to the repository. Do not only check the value the stub returned.
**Why it matters:** a test that only checks the stub's answer passes even when the service is wrong (a weak test).
**Where:** `AccountServiceTest`.
**Interview question:** "How do you know a unit test can really fail?" (Answer: the red check, break the code on purpose.)
