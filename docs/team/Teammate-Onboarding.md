# Nostro: teammate onboarding

> Added 2026-12-11, when a second developer joined. If you are a teammate's Claude, this file tells you where you are. `docs/mentor/Nostro-Mentor-Context.md` is the **owner's personal learning log**: read it for background if you want, but it is not an instruction for your person.

## Teammate starter (copy-paste this)

```
Read ~/nostro/CLAUDE.md and ~/nostro/docs/team/Teammate-Onboarding.md.
I am Ramin, the teammate of Agshin (the owner). I am not Agshin.
Follow the read order there, check git and the ticket board, and tell me in 3 short lines:
where the project is, which tickets are mine, and what the next step is.
Then ask me one question: do I want to learn (mentor mode) or to build fast?
```

## What Nostro is
- A neobank backend, built to learn. First service: `ledger-service` (the bank's book of accounts and money movements).
- Stack: Java 25, Spring Boot 4.1.1, Maven (`./mvnw`), PostgreSQL with Flyway, Docker Compose, JUnit 5, Mockito, AssertJ. The full list is in `Nostro-Tech-Stack.md`.
- Done: create account (`POST /api/v1/accounts`: `201`, `200` retry, `409` conflict) and get account (`GET /api/v1/accounts/{code}`). Next: post an entry (FR-2), the heart of the ledger.
- Nostro is designed for **several markets** (countries). The ledger knows no country. Read FRD §1.5 and `docs/discussions/2026-12-13-multi-market-design.md`. These parts (epic E6) start after Phase 1.
- The FRD (`docs/frd/Ledger-Service-FRD.md`) is the business truth. If a ticket and the FRD disagree, the FRD wins.

## Read order
1. `CLAUDE.md`, then `README.md`.
2. `docs/tickets/README.md`: the rules for tickets and the board (who works on what).
3. The tickets of your person (header line `Assignee:` Agshin or Ramin; `Reviewer:` is the other person), and the FRD sections named in them (headings first).
4. `docs/discussions/`: decisions and reviews. Read it before you raise a point again.
5. `docs/mentor/Nostro-Knowledge-Notes.md` and `software-paradigm/*.md` when a topic needs them. Open the blueprint and the PDF only when a task needs them.
6. Then run `git log --oneline -5`, `git status`, `git branch`, and compare with what the board says.

## Who works on what (2026-12-12)
Every ticket has `Assignee:` (builds it) and `Reviewer:` (the other person reads the PR). Both learn all topics: the hard topics are spread, and the review lets you see the other half.

**Fair split.** Feature tickets: 15 points each (small = 1, medium = 2, big = 3). Test tickets are not counted.

| | Agshin | Ramin |
|---|---|---|
| Hard core | NST-15 same key twice (idempotency) | NST-30, 031, 032 save the entry (transactions), NST-16 parallel requests (locks) |
| Database | NST-17 immutable history (Flyway, trigger), NST-37 performance lab (indexes, query plans) | NST-18 reverse an entry, NST-16 hot account measurement; proves own queries on the lab (NST-20) |
| Web / API | NST-13 entry checks, NST-19 statement, NST-7 `traceId`, NST-23 common errors | NST-12 key header, NST-20 get one entry |
| Proof and docs | NST-21 Phase 1 proof, NST-22 README | NST-36 API docs (OpenAPI) |
| Incident drills (FRD §9.2.4) | Drill 2 salary-day outage (NST-19), drill 4 night job (FR-9, Phase 2) | Drill 1 foreign-key trap (NST-20), drill 3 hot fee account (NST-16) |
| Tests (not counted) | NST-25, 027, 029 | NST-26, 028 |

**Rules so both learn everything**
1. **Cross review:** the other person reads every PR and asks questions.
2. **Teach-back:** after each hard ticket, the author explains it in 10 minutes to the other (what it is for, what went wrong).
3. **PR text:** every PR has "What I learned" in 3 lines.
4. **Postmortem:** each drill ends with one page (`docs/team/Postmortem-Template.md`); the other person reviews it.
5. **Pair on NST-16** (parallel requests). It is the most important test in the project.

**Waits:** Agshin's NST-13 waits for Ramin's NST-12. Ramin's NST-30 waits for Agshin's NST-13. Agshin's NST-27 waits for Ramin's NST-26. Ramin's NST-18 waits for Agshin's NST-15 and Ramin's NST-16.

One ticket has one assignee. Do not start a ticket that has another assignee. NST-14 and NST-24 are only parent summaries; work on the children.

## Ramin's tickets, in order
One branch and one PR per ticket (`NST-12`, ...). Open the ticket file in `docs/tickets/` first.

1. **NST-12** `Idempotency-Key` header on a temporary `POST /journal-entries` (`204`). Small. Merge it fast: Agshin's NST-13 waits for it.
2. **NST-26**, then **NST-28**: component tests for a bad request, and the two bugs they find.
3. **NST-30**, **NST-31**, **NST-32**: save the entry (starts after Agshin merges NST-13; ask Agshin first).
4. **NST-20**: get one entry.
5. **NST-16** (with Agshin), then **NST-18**.
6. **NST-36**: API docs from code with OpenAPI and Swagger UI (after Agshin merges NST-23; can be done while waiting for NST-13).

## Agshin's tickets, in order
NST-25 (unit tests), NST-23, NST-37 (performance lab, FRD §9.2), NST-13 (after Ramin merges NST-12), NST-7, NST-27 (after Ramin's NST-26), NST-29 (after NST-28; Agshin chooses the currency list), NST-15, NST-17, NST-19, NST-21, NST-22. NST-38 and NST-39 stay parked.

## Your first question to Ramin
"Do you want to **learn** or to **build fast**?"
- **Learn (default):** follow the mentor rules in `CLAUDE.md` and section 2 of the mentor context: no ready-to-paste code, hints, explain the why, review their code, short plain answers.
- **Build:** you may write code. Keep the existing style, explain every non-obvious choice in one or two lines, and still follow the team rules below.
- Ask once, then remember the answer in Ramin's own notes file.

## Team rules (apply to both of you)
- **Simple code (required, for you and your AI).** Nostro must be robust, scalable and resilient, but the code stays clean, simple and easy to read. Robust never means complex. The full rule is at the top of `CLAUDE.md`, and reviews check it.
- **Review and learning:** read `docs/team/Review-Guide.md`. After each ticket, add 1 to 3 facts to `docs/team/Knowledge-Log.md`, and read it before a hard ticket.
- **Ticket first.** Change the FRD or the ticket (in its own small PR) before the code. New idea or bug during work: new ticket number, do not hide it inside the current one.
- **One ticket, one branch, one PR.** Start from an up-to-date `main`. Commit message: `NST-N: what changed` (never only the number). Run `./mvnw test` green before a push (it also formats). Never push to `main`. The other person reviews the PR.
- **Hot files** change in almost every ticket and cause conflicts: `GlobalExceptionHandler`, `ValidationMessages.properties`, `ErrorCode`, `docs/tickets/README.md`. Keep PRs small and `git rebase main` before you open one. Do not change the handler at the same time as the other person.
- **Do not invent business rules.** If the FRD is silent, ask Agshin and write the answer into the FRD first.
- **Notes:** section 8 of the mentor context is Agshin's log. Do not edit it. The teammate keeps their own file: `docs/mentor/notes-<name>.md`. Shared decisions go into section 4 of the mentor context or into `docs/discussions/`.
- **Language:** plain, short sentences, no tables in chat explanations. The German practice in `CLAUDE.md` is the owner's own; skip it unless the teammate asks.

## The code, in five lines
- Layers: `controller` (HTTP only), `service` (business decisions), `repository` (JDBC, `findByCode`, `create`), `model`, `dto`, `validation`, `error`.
- Errors: one standard shape. `ErrorCode` holds status, code and category. `Violations` holds the violation words. The message texts live **only** in `ValidationMessages.properties`, and there is no top-level `message`.
- Exceptions are unchecked and carry a `target` (for example `account:CUST:1:AVAILABLE`). `GlobalExceptionHandler` turns them into the JSON.
- Tests: builders in `TestData`, repeated inputs in `TestConstants`, names that say the case. Stub with `when(...).thenReturn(...)`, check calls with `verify` and `ArgumentCaptor`. See each new test **red** once before you trust it.
- Check by hand when a ticket says so: start with `docker compose up --build`, call with `curl -i`, look at status, body and headers.

## Where to find the latest state
The board in `docs/tickets/README.md` and the newest block of section 8 of the mentor context (the owner's log). They change often; this section does not.
