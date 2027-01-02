# Tickets: how we work

The FRD tells the whole business story. A ticket tells **one piece of work**: what to build, how we know it is done, and what it needs first. If a ticket and the FRD disagree, **the FRD wins**. Fix the ticket, or change the FRD on purpose and write it in the FRD change history.

## Roles
- **Owner as developer:** builds the ticket, writes the code.
- **Owner as BA (with the mentor):** writes and orders the tickets.
- **Mentor (Claude):** writes tickets, reviews the work, gives hints. Does not write ready code.

## The ticket file
One file per ticket: `NST-N-short-name.md`. `NST` is the Jira key of the Nostro space, and the number is the Jira number: `NST-23-common-request-errors.md` is https://aqsinaxmedli.atlassian.net/browse/NST-23. The number never changes and is never reused. Use the Jira key, without leading zeros, in branch names (`NST-23`), commit messages (`NST-23: …`) and PR titles, so Jira links them.

Older tickets were called `LED-NNN` (ledger) and `NOS-NNN` (platform). Each file keeps its old ID in the header (`Old ID`). `LED-001`…`LED-037` became `NST-1`…`NST-37`, and `NOS-001`…`NOS-009` became `NST-38`…`NST-46`. Old branches and commits keep their old names.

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
3. One ticket = one or more commits. The commit message starts with the ticket number: `NST-9: save the account`.
4. A ticket that grows too big is split. Add a new number. Do not stretch the old one.
5. New idea or bug during work: make a new ticket. Do not hide it inside the current one.
6. **New code brings its tests in the same ticket.** A new validator and its unit tests (one per rule row) go in one PR. A separate test ticket only for old code that has no tests yet (like NST-25). (Agshin, 2026-12-14.)

## Epics
- **E0 Foundation:** skeleton, Docker, tables, housekeeping.
- **E1 Accounts (FR-1):** create an account, plus the shared error and trace ID.
- **E2 Balance and statement (FR-5, FR-6, FR-7):** reading.
- **E3 Post an entry (FR-2):** the heart.
- **E4 Safety (FR-3 and the final proof).**
- **E6 Markets (several countries):** market profile, audit trail, cells, compliance, KYC, reporting, cross-market transfer. Starts after Phase 1. See `docs/discussions/2026-12-13-multi-market-design.md`.
- **E5 Reversal (FR-4).**
- **E7 Cards (proposal, not in Jira yet):** card-service, two-phase holds, a Pismo-style processor adapter, an ISO 8583 simulator, PCI DSS. Starts after the FR-8 holds. See `docs/discussions/2026-12-18-cards-and-card-processors.md` (§11: what comes in which phase).

## Board (updated 2026-11-07)

### ✅ Done
- NST-1 Project skeleton
- NST-2 Postgres and the app in Docker Compose
- NST-3 Database tables with Flyway (V1–V4)
- NST-4 First endpoint: `POST /accounts` accepts a body
- NST-5 Commit the work so far (done in one commit to `main`, `8d075bb`; weak message, a lesson)
- NST-6 One standard error answer (merged 2026-11-07, PR #1; extra handlers moved to NST-23)

- NST-9 FR-1: save the account and answer `201` with a body (merged 2026-11-16, PR #2)

- NST-10 FR-1: safe retry and conflict (merged 2026-12-08, PR #4)
- NST-11 FR-5: get an account and its balance (merged 2026-12-08, PR #5; commit message was only `LED-011`, a lesson)
- NST-25 Unit tests for the three request checks (merged 2026-12-15, PR #10)

### 🔨 In progress
- NST-23 Common request errors in the standard shape (Agshin, started 2026-12-15)

### 🔍 In review
- NST-8 FR-1: check the create-account request (merged 2026-11-17, PR #3; tests in NST-24)

### ⬜ To do, in the order we suggest
3. NST-7 `traceId` on every answer (Agshin)
6a. NST-24 FR-1: automated tests for the request checks (split on 2026-12-11 into NST-25 to NST-29)
   - ~~NST-25 Unit tests for the three request checks (Agshin)~~ ✅ done
   - NST-26 Component tests: a bad request gets the right `400` (Ramin)
   - NST-27 Component tests: the good answers and the conflicts (Agshin)
   - NST-28 Fix: the right violation wins, and `currency` has a clear message (Ramin)
   - NST-29 Only supported currencies are accepted (Agshin; chooses the list first)
6b. NST-23 Common request errors in the standard shape (broken JSON, wrong method, unknown URL, catch-all) (Agshin) → 🔨 in progress
6c. NST-36 API docs from code with OpenAPI and Swagger UI (Ramin; after NST-23)
6d. NST-37 Performance lab: realistic data, load tool, query proof (Agshin; FRD §9.2). Incident drills: 1 in NST-20 (Ramin), 2 in NST-19 (Agshin), 3 in NST-16 (Ramin), 4 with FR-9 in Phase 2 (Agshin)
8. NST-12 `Idempotency-Key` header (Ramin)
9. NST-13 FR-2: check the entry request (Stage A) (Agshin)
   - NST-49 Refuse an entry with the same account on both sides (follow-up of NST-13, created 2027-01-02; assignee open)
10. NST-14 FR-2: save the entry in one transaction (Stage B) (split on 2026-12-12 into NST-30 to NST-32)
   - NST-30 Save the entry in one transaction, good path (Ramin)
   - NST-31 The accounts must exist and match the currency (Ramin)
   - NST-32 No overdraft, and nothing is written (Ramin)
11. NST-15 FR-2: same key twice moves money once (Agshin)
12. NST-16 FR-2: parallel requests are safe (Ramin)
13. NST-17 FR-3: the database refuses to change history (Agshin)
14. NST-18 FR-4: reverse an entry (Ramin)
15. NST-19 FR-6: account statement (Agshin)
16. NST-20 FR-7: get one entry (Ramin)
17. NST-21 Phase 1 proof: examples 1–3 and the definition of done (Agshin)
18. NST-22 Update the README (Agshin)

### ⬜ E6 Markets (after Phase 1, NST-21; assignees decided then)
- NST-33 Market profile: one build, one profile per market
- NST-34 Audit trail with a hash chain
- NST-35 Inter-cell accounts and the two entries of a cross-market transfer
- NST-40 `compliance-service` and the `ComplianceRules` strategy
- NST-41 Market rules in the database, with a start date
- NST-42 `kyc-service` with a stub adapter
- NST-43 Two market cells on your computer (data residency)
- NST-44 Gateway: send each request to the home market
- NST-45 `reporting-service`: one regulator report from events
- NST-46 A transfer between two markets (saga in `payment-service`)

### ⬜ DevOps track (alongside, one at a time)
- NST-39 Local CI with Jenkins in Docker (after NST-9 is merged)

### ⏸ Parked (not for Phase 1)
- NST-38 Shared error library for all Nostro services (starts when the second service exists)

Phase 2 and 3 (FR-8 to FR-11) get tickets when Phase 1 is done.

## Template for a new ticket

    # NST-N · Title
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
