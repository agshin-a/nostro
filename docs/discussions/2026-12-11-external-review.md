# Discussion: external review of the project (2026-12-11)

Another AI reviewed the repository and gave a list of findings. We checked each claim against the real code and docs. This page says which are true, where each one is already planned, and which we ignore. Read it before you raise the same point again.

How to read the sorting:
- **Planned:** true, and a ticket or a decision already covers it. No action now.
- **Low priority:** true, small, later.
- **Not needed:** wrong, or too early for this project.

## Planned (true, already in a ticket or decision)

- **Wrong violation wins.** In `GlobalExceptionHandler`, `bestError` uses `VIOLATION_PRIORITY.indexOf(...)`. A violation that is not in the list gets `-1` and wins over `REQUIRED`. Ticket: **NST-24**.
- **Raw library key leaks.** `@Size(min = 3, max = 3)` on `currency` has no message key, so the `violation` can be a long library text. Ticket: **NST-24**.
- **`traceId` is a placeholder.** Ticket: **NST-7**.
- **Spring's plain `500` body and other common request errors** (broken JSON, wrong method, unknown URL). Ticket: **NST-23**.
- **`Location` header of the `201`.** The owner deferred it on 2026-11-09. Now that `GET /accounts/{code}` exists (NST-11), we can add it, or remove it from the FRD. Decide later.
- **Insert, catch `DuplicateKeyException`, then read, breaks inside a transaction.** True for PostgreSQL: a failed statement aborts the whole transaction, so the next read fails. Today there is no `@Transactional` on `save`, so it works. It matters from NST-14 and NST-15 (entry saving). The other way, `INSERT ... ON CONFLICT DO NOTHING`, is written in the NST-10 ticket as the later experiment. Use it when we meet a transaction.
- **Database guards:** check constraints (amount > 0, side `D` or `C`, allowed account types, no negative balance unless allowed), a per-account sequence number, a trigger that checks debits equal credits, two database users, indexes. These belong to the entry tables of FR-2 and to **NST-17**.
- **Tests against a real PostgreSQL.** The repository is mocked in the unit tests. Testcontainers is already agreed as the tool. It comes with the integration test tickets.

## Planned, but we add one more item

- **Pseudo-currencies pass the check.** `CurrencyValidator` accepts every currency Java knows, including `XXX`, `XAU` and old codes. Some have no decimals (`getDefaultFractionDigits()` is `-1`), which would break `Balance.of`. A bank needs a short list of supported currencies. Suggested: add it to **NST-24**.

## Low priority (true, later)

- **Docs disagree.** `README.md`, `Nostro-Tech-Stack.md` and the blueprint still say "modular monolith". The mentor notes record the switch to separate services (2026-10-15). The docs are stale. A small cleanup, when we update the README (NST-22).
- **No CI.** Five PRs were merged with no automated build. The plan is Jenkins in Docker (**NST-39**). GitHub Actions would be the faster alternative. The owner decides.
- **Dockerfile** uses a full JDK image, runs as root, and needs a jar built outside Docker. DevOps track.
- **The formatter rewrites code on every build.** In CI it should only check. Do it when CI exists.
- **`workspace.json`** (Obsidian) is tracked. Trivial: add it to `.gitignore`.
- **Unknown JSON fields are not rejected** (FRD §8.5, rule 2). Check if a ticket covers it. If not, add it to NST-23.
- **The BR-1.7 error may point to the wrong `target`.** Not checked yet. Test it by hand when we touch NST-24.

## Not needed (wrong, or too early)

- **".DS_Store is tracked":** not true. It is in `.gitignore` and no copy is tracked.
- **Most of the tool list** (Keycloak, Vault, k6, Toxiproxy, Grafana stack, outbox with Kafka, and others): too early. We add a tool when a ticket needs it. For now: Testcontainers, tracing for NST-7, and later a contract (OpenAPI).
- **"Leave out OpenSearch, Kubernetes..."**: these stay in the learning plan for later. They do not block Phase 1.
- **"Cap it at three services until Phase 1 is done":** agreed in spirit. We have one service.

## One point we agree with

**Get to FR-2 soon.** Idempotency, locking and all-or-nothing saving are where the real learning is. Next tickets: NST-12 (the header), NST-13 and NST-14 (post an entry).
