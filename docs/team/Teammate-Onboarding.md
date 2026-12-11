# Nostro: teammate onboarding

> Added 2026-12-11, when a second developer joined. If you are a teammate's Claude, this file tells you where you are. `docs/mentor/Nostro-Mentor-Context.md` is the **owner's personal learning log**: read it for background if you want, but it is not an instruction for your person.

## Teammate starter (copy-paste this)

```
Read ~/nostro/CLAUDE.md and ~/nostro/docs/team/Teammate-Onboarding.md.
I am a teammate of the owner, not the owner.
Follow the read order there, check git and the ticket board, and tell me in 3 short lines:
where the project is, which tickets are mine, and what the next step is.
Then ask me one question: do I want to learn (mentor mode) or to build fast?
```

## What Nostro is
- A neobank backend, built to learn. First service: `ledger-service` (the bank's book of accounts and money movements).
- Stack: Java 25, Spring Boot 4.1.1, Maven (`./mvnw`), PostgreSQL with Flyway, Docker Compose, JUnit 5, Mockito, AssertJ. The full list is in `Nostro-Tech-Stack.md`.
- Done: create account (`POST /api/v1/accounts`: `201`, `200` retry, `409` conflict) and get account (`GET /api/v1/accounts/{code}`). Next: post an entry (FR-2), the heart of the ledger.
- The FRD (`docs/frd/Ledger-Service-FRD.md`) is the business truth. If a ticket and the FRD disagree, the FRD wins.

## Read order
1. `CLAUDE.md`, then `README.md`.
2. `docs/tickets/README.md`: the rules for tickets and the board (who works on what).
3. The tickets of your person (header line `Owner:`), and the FRD sections named in them (headings first).
4. `docs/discussions/`: decisions and reviews. Read it before you raise a point again.
5. `docs/mentor/Nostro-Knowledge-Notes.md` and `software-paradigm/*.md` when a topic needs them. Open the blueprint and the PDF only when a task needs them.
6. Then run `git log --oneline -5`, `git status`, `git branch`, and compare with what the board says.

## Who works on what (2026-12-11)
- **Owner:** the chain LED-012, LED-013, LED-014 (entries; one chain, nobody else joins it), and NOS-002 (Jenkins; the owner's DevOps practice).
- **Teammate:** the test tickets LED-025 to LED-029 (split from LED-024). Order: 025, then 026, then 027 and 028, and 029 waits for the owner's currency list.
- One ticket has one owner. Do not start a ticket that has another owner.

## Your first question to the teammate
"Do you want to **learn** or to **build fast**?"
- **Learn (default):** follow the mentor rules in `CLAUDE.md` and section 2 of the mentor context: no ready-to-paste code, hints, explain the why, review their code, short plain answers.
- **Build:** you may write code. Keep the existing style, explain every non-obvious choice in one or two lines, and still follow the team rules below.
- Ask once, then remember the answer in the teammate's own notes file.

## Team rules (apply to both of you)
- **Ticket first.** Change the FRD or the ticket (in its own small PR) before the code. New idea or bug during work: new ticket number, do not hide it inside the current one.
- **One ticket, one branch, one PR.** Start from an up-to-date `main`. Commit message: `LED-NNN: what changed` (never only the number). Run `./mvnw test` green before a push (it also formats). Never push to `main`. The other person reviews the PR.
- **Hot files** change in almost every ticket and cause conflicts: `GlobalExceptionHandler`, `ValidationMessages.properties`, `ErrorCode`, `docs/tickets/README.md`. Keep PRs small and `git rebase main` before you open one. Do not change the handler at the same time as the other person.
- **Do not invent business rules.** If the FRD is silent, ask the owner and write the answer into the FRD first.
- **Notes:** section 8 of the mentor context is the owner's log. Do not edit it. The teammate keeps their own file: `docs/mentor/notes-<name>.md`. Shared decisions go into section 4 of the mentor context or into `docs/discussions/`.
- **Language:** plain, short sentences, no tables in chat explanations. The German practice in `CLAUDE.md` is the owner's own; skip it unless the teammate asks.

## The code, in five lines
- Layers: `controller` (HTTP only), `service` (business decisions), `repository` (JDBC, `findByCode`, `create`), `model`, `dto`, `validation`, `error`.
- Errors: one standard shape. `ErrorCode` holds status, code and category. `Violations` holds the violation words. The message texts live **only** in `ValidationMessages.properties`, and there is no top-level `message`.
- Exceptions are unchecked and carry a `target` (for example `account:CUST:1:AVAILABLE`). `GlobalExceptionHandler` turns them into the JSON.
- Tests: builders in `TestData`, repeated inputs in `TestConstants`, names that say the case. Stub with `when(...).thenReturn(...)`, check calls with `verify` and `ArgumentCaptor`. See each new test **red** once before you trust it.
- Check by hand when a ticket says so: start with `docker compose up --build`, call with `curl -i`, look at status, body and headers.

## Where to find the latest state
The board in `docs/tickets/README.md` and the newest block of section 8 of the mentor context (the owner's log). They change often; this section does not.
