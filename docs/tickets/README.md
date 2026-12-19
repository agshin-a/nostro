# Tickets: how we work

The FRD tells the whole business story. A ticket tells **one piece of work**: what to build, how we know it is done, and what it needs first. If a ticket and the FRD disagree, **the FRD wins**. Fix the ticket, or change the FRD on purpose and write it in the FRD change history.

## Roles
- **Owner as developer:** builds the ticket, writes the code.
- **Owner as BA (with the mentor):** writes and orders the tickets.
- **Mentor (Claude):** writes tickets, reviews the work, gives hints. Does not write ready code.

## The ticket file
One file per ticket: `LED-NNN-short-name.md`. `LED` is the ledger service. The number never changes and is never reused.

Each ticket has:
- **Header:** epic, type, status, assignee (the developer who builds it), reviewer (the other developer reads the PR), depends on, FRD sections.
- **Story:** "As a ..., I want ..., so that ...".
- **Business requirement:** why the business needs this, in plain words, so the ticket can be read alone. (Rule of 2026-11-18, owner.)
- **Rules:** the business rules this ticket covers, written out in short, with the BR number. Point to the FRD section only for the long details (tables, diagrams, the full error list).
- **Acceptance criteria:** a checklist. The AC numbers come from the FRD.
- **Notes for the developer:** questions and hints, no code.

Types: **Story** (a thing a caller can do), **Task** (technical work), **Chore** (housekeeping).

## Status
⬜ To do → 🔨 In progress → 🔍 In review → ✅ Done

Rules:
1. Work on **one** ticket at a time.
2. A ticket is ✅ only when every box is ticked **and** the mentor has reviewed it.
3. One ticket = one or more commits. The commit message starts with the ticket number: `LED-009: save the account`.
4. A ticket that grows too big is split. Add a new number. Do not stretch the old one.
5. New idea or bug during work: make a new ticket. Do not hide it inside the current one.
6. **New code brings its tests in the same ticket.** A new validator and its unit tests (one per rule row) go in one PR. A separate test ticket only for old code that has no tests yet (like LED-025). (Agshin, 2026-12-14.)

## Epics
- **E0 Foundation:** skeleton, Docker, tables, housekeeping.
- **E1 Accounts (FR-1):** create an account, plus the shared error and trace ID.
- **E2 Balance and statement (FR-5, FR-6, FR-7):** reading.
- **E3 Post an entry (FR-2):** the heart.
- **E4 Safety (FR-3 and the final proof).**
- **E6 Markets (several countries):** market profile, audit trail, cells, compliance, KYC, reporting, cross-market transfer. Starts after Phase 1. See `docs/discussions/2026-12-13-multi-market-design.md`.
- **E5 Reversal (FR-4).**

## Board (updated 2026-11-07)

### ✅ Done
- LED-001 Project skeleton
- LED-002 Postgres and the app in Docker Compose
- LED-003 Database tables with Flyway (V1–V4)
- LED-004 First endpoint: `POST /accounts` accepts a body
- LED-005 Commit the work so far (done in one commit to `main`, `8d075bb`; weak message, a lesson)
- LED-006 One standard error answer (merged 2026-11-07, PR #1; extra handlers moved to LED-023)

- LED-009 FR-1: save the account and answer `201` with a body (merged 2026-11-16, PR #2)

- LED-010 FR-1: safe retry and conflict (merged 2026-12-08, PR #4)
- LED-011 FR-5: get an account and its balance (merged 2026-12-08, PR #5; commit message was only `LED-011`, a lesson)
- LED-025 Unit tests for the three request checks (merged 2026-12-15, PR #10)

### 🔨 In progress
- LED-023 Common request errors in the standard shape (Agshin, started 2026-12-15)

### 🔍 In review
- LED-008 FR-1: check the create-account request (merged 2026-11-17, PR #3; tests in LED-024)

### ⬜ To do, in the order we suggest
3. LED-007 `traceId` on every answer (Agshin)
6a. LED-024 FR-1: automated tests for the request checks (split on 2026-12-11 into LED-025 to LED-029)
   - ~~LED-025 Unit tests for the three request checks (Agshin)~~ ✅ done
   - LED-026 Component tests: a bad request gets the right `400` (Ramin)
   - LED-027 Component tests: the good answers and the conflicts (Agshin)
   - LED-028 Fix: the right violation wins, and `currency` has a clear message (Ramin)
   - LED-029 Only supported currencies are accepted (Agshin; chooses the list first)
6b. LED-023 Common request errors in the standard shape (broken JSON, wrong method, unknown URL, catch-all) (Agshin) → 🔨 in progress
6c. LED-036 API docs from code with OpenAPI and Swagger UI (Ramin; after LED-023)
6d. LED-037 Performance lab: realistic data, load tool, query proof (Agshin; FRD §9.2). Incident drills: 1 in LED-020 (Ramin), 2 in LED-019 (Agshin), 3 in LED-016 (Ramin), 4 with FR-9 in Phase 2 (Agshin)
8. LED-012 `Idempotency-Key` header (Ramin)
9. LED-013 FR-2: check the entry request (Stage A) (Agshin)
10. LED-014 FR-2: save the entry in one transaction (Stage B) (split on 2026-12-12 into LED-030 to LED-032)
   - LED-030 Save the entry in one transaction, good path (Ramin)
   - LED-031 The accounts must exist and match the currency (Ramin)
   - LED-032 No overdraft, and nothing is written (Ramin)
11. LED-015 FR-2: same key twice moves money once (Agshin)
12. LED-016 FR-2: parallel requests are safe (Ramin)
13. LED-017 FR-3: the database refuses to change history (Agshin)
14. LED-018 FR-4: reverse an entry (Ramin)
15. LED-019 FR-6: account statement (Agshin)
16. LED-020 FR-7: get one entry (Ramin)
17. LED-021 Phase 1 proof: examples 1–3 and the definition of done (Agshin)
18. LED-022 Update the README (Agshin)

### ⬜ E6 Markets (after Phase 1, LED-021; assignees decided then)
- LED-033 Market profile: one build, one profile per market
- LED-034 Audit trail with a hash chain
- LED-035 Inter-cell accounts and the two entries of a cross-market transfer
- NOS-003 `compliance-service` and the `ComplianceRules` strategy
- NOS-004 Market rules in the database, with a start date
- NOS-005 `kyc-service` with a stub adapter
- NOS-006 Two market cells on your computer (data residency)
- NOS-007 Gateway: send each request to the home market
- NOS-008 `reporting-service`: one regulator report from events
- NOS-009 A transfer between two markets (saga in `payment-service`)

### ⬜ DevOps track (alongside, one at a time)
- NOS-002 Local CI with Jenkins in Docker (after LED-009 is merged)

### ⏸ Parked (not for Phase 1)
- NOS-001 Shared error library for all Nostro services (starts when the second service exists)

Phase 2 and 3 (FR-8 to FR-11) get tickets when Phase 1 is done.

## Template for a new ticket

    # LED-NNN · Title
    - **Epic:**
    - **Type:** Story | Task | Chore
    - **Status:** ⬜ To do
    - **Depends on:**
    - **FRD:**

    ## Story
    As a ..., I want ..., so that ...

    ## Rules
    - BR-x.y ...

    ## Acceptance criteria
    - [ ] AC-x.y ...

    ## Notes for the developer
    - Questions and hints. No ready code.
