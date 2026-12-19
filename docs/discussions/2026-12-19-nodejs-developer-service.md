# Discussion: which service a Node.js developer builds (2026-12-19)

- **Date:** 2026-12-19
- **Asked by:** Agshin: "A Node.js developer wants to join. Which service does Nostro really need?"
- **Written by:** Claude, in the role of a senior product owner
- **Status:** proposal. Nothing is decided. Nothing is in Jira.
- **See also:** `2026-12-19-real-needs-nodejs-services.md` (same day): real needs beyond the plan, and `vop-service` as the Node.js developer's own service. `account-service` stays the base it reads from.

## The answer in one line

The Node.js developer builds **`account-service`** in **TypeScript**: the bank's front desk. It opens a customer's bank account (with an IBAN) and shows its balance, which it reads live from the ledger. It never moves money.

## How we chose

A product owner asks five questions about each candidate:

1. **Need:** does the product need it now, or later?
2. **Ready:** can it start today, or does it wait for Kafka, Keycloak or the cells?
3. **Risk:** can a mistake lose money?
4. **Fit:** is it work Node.js is good at (HTTP, JSON, calling other services)?
5. **Team:** does it help Agshin and Ramin, or slow them down?

## Why `account-service`

1. **The ledger was built for it.** FRD §2.7 and §3 name `account-service` as a Phase 1 caller. NST-9, NST-10, NST-11 and NST-27 are written as "As `account-service`, I want ...". Today Bruno plays that role. The ledger has no real customer yet.
2. **It can start today.** It needs two ledger endpoints, and both are on `main`: `POST /api/v1/accounts` (NST-9, NST-10) and `GET /api/v1/accounts/{code}` (NST-11). No Kafka, no Keycloak, no second cell.
3. **It unblocks parked work:**
   - Failure drills. Decided on 2026-10-17: they start "once `ledger-service` and `account-service` talk to each other in Docker Compose".
   - NST-38, shared errors: "starts when the second service exists".
   - NST-7, `traceId`: one ID through two services, not one.
   - NST-36, OpenAPI: a real team generates its client from it.
   - Retries with jitter (`software-paradigm/resilience.md`): "comes back when `account-service` calls `ledger-service`".
   - Open API questions get a real customer to answer them. Example: the `Location` header of the `201` (add it, or remove it from the FRD?).
4. **No money risk.** It moves no money and keeps no balance (G4). The money core stays in Java.
5. **No waiting, no conflicts.** It is a new folder. It does not touch `GlobalExceptionHandler` or the other hot files. Agshin and Ramin keep their Phase 1 order.
6. **The first thing a person can see.** "Open an account and see 0.00" is the first demo of a bank, not only of a ledger.

## Why not the others (yet)

| Service | Why not first | When it fits the Node.js developer |
|---|---|---|
| `payment-service` | It moves money: idempotency, sagas, later Temporal. It is the Java team's main lesson and the highest risk. | Never in Node.js. It stays Java. |
| `notification-service` | Node.js is great at it (push, e-mail, SMS). But it listens to events, and events need Kafka (FR-10, Phase 2). | Step 2, in Phase 2. |
| BFF (the API for the web and mobile app) | Node.js's best-known job, with GraphQL for reads (decision 2026-10-10). But there is no app yet, and it needs `account-service` and `payment-service` behind it. | Step 3, when an app or Keycloak arrives. |
| `kyc-service`, `compliance-service`, `reporting-service`, gateway | Epic E6. All start after Phase 1. `reporting-service` also needs Kafka. | Later. `kyc-service` (vendor webhooks) is a good Node.js job. |
| `card-processor-simulator` | Epic E7, after the FR-8 holds (Phase 2). | Later. Its JSON face fits Node.js. |
| `rail-simulator` (fake sponsor bank) | Stage 4 (T35). It needs `payment-service` first. | Later. |

## The honest cost of a second language

Blueprint principle 5 says "one language". A second language must earn its place. What it costs:

- **Two toolchains:** Maven and npm. Jenkins (NST-39) builds both. Two Dockerfiles.
- **Reviews:** Agshin and Ramin must read TypeScript.
- **Nothing shared as code:** a Java jar cannot run in Node.js. So NST-38 changes (decision B below).

How we keep the cost small:

- **TypeScript in strict mode**, never plain JavaScript. Types catch many mistakes the Java compiler would catch.
- **NestJS** as the framework (a suggestion; the developer decides). It looks like Spring: `@Controller`, services with injection, an exception filter (`@Catch`) in the role of `@RestControllerAdvice`, and `ValidationPipe` in the role of `@Valid`. Java reviewers can read it on day one.
- **One contract for both languages:** the same error shape, the same `NOS` codes, the same `traceId` header, the same money format.
- **A DevOps plus:** a pipeline that builds two languages is what real companies run. It fits Agshin's DevOps goal.

The rule we keep: **money logic stays in Java.** Node.js owns the edges: opening and showing accounts now, later notifying customers and serving the app.

## What `account-service` is

The picture from FRD §2.7:

```
account-service (what the customer sees)        ledger-service (the money)
┌──────────────────────────────┐               ┌──────────────────────────┐
│ bank account 123             │     has       │ CUST:123:AVAILABLE       │
│ owner: customer 42           │ ────────────► │ LIABILITY, PLN, 0.00     │
│ IBAN PL61 1090 ...           │               └──────────────────────────┘
│ currency PLN, status ACTIVE  │
└──────────────────────────────┘
```

- It knows: who owns the account, its IBAN, its currency, its status.
- It does not know the balance. It asks the ledger every time (G4, FRD §1.4).

## Version 1: what is in, what is out

**In:**

1. **Open a bank account:** make an IBAN, create `CUST:<id>:AVAILABLE` in the ledger, save the bank account. The caller sends an `Idempotency-Key`, so a double tap opens one account, not two.
2. **Get one bank account** with its live balance from the ledger (`Cache-Control: no-store`, like NST-11).
3. **List a customer's bank accounts.**
4. **Only the owner sees an account.** Another customer gets `404`, not `403`. A `403` would tell them that the account exists.
5. **Errors** in the standard shape: the `NOS` codes, plus its own `ACC` codes (3 letters + 4 digits, like `LDG`).
6. **`traceId`:** read from the request, sent on to the ledger, written in every log line.
7. **The ledger is slow or down:** a short timeout, a few retries with jitter, then a clear `503 NOS4002`.

**Out of version 1:**

- Login. Until Keycloak (T23), the customer ID comes in a temporary header, marked "temporary" everywhere. Like the ledger, the API is open on localhost in Phase 1.
- The customer profile (name, address, PESEL). That is `customer-service`, later.
- Deposits and transfers. That is `payment-service`. Bruno keeps playing it (FRD A1).
- The `HELD` ledger account: Phase 2 (FR-8).
- Closing or blocking an account, more currencies, more markets.

## The one hard part: two saves in two services

**Story.** Customer 42 opens an account. `account-service` saves "account 123, `PENDING`". It asks the ledger to create `CUST:123:AVAILABLE`. The ledger creates it, but the answer is lost on the network.

- **Without a plan:** a crash at the wrong second leaves the two services disagreeing. The customer may see an account that has no money pot behind it.
- **With the plan:** `account-service` asks again with the same code. The ledger answers `200` (the safe retry from NST-10). Then the account becomes `ACTIVE`. An account stuck in `PENDING` is finished by the next retry.

This is the first real distributed problem in Nostro. Two services have no shared database transaction, so every step must be safe to repeat.

## Rules `account-service` must keep

| # | Rule | Why |
|---|---|---|
| R1 | It never posts an entry. | Money moves only through `payment-service` (FRD §3). |
| R2 | It never stores a balance. | Two copies drift apart (G4, FRD §1.4). |
| R3 | It keeps an amount as a string, `"350.00"`, exactly as the ledger sends it. It never turns it into a JavaScript number. | A JavaScript number is a floating-point number: `0.1 + 0.2` gives `0.30000000000000004` (blueprint §5.4). |
| R4 | Every call to the ledger has a short timeout. | Node.js's built-in `fetch` has no short timeout. One stuck ledger call can hold a request for minutes. |
| R5 | Retries only for calls that are safe to repeat, with jitter. | 1,000 clients that retry at the same second take the ledger down again (`resilience.md`). |
| R6 | Only the owner sees an account. Others get `404`. | Stops a customer from reading someone else's account by changing an ID (IDOR, blueprint §8.3). |
| R7 | No `if (market == ...)` in the code. The currency and the IBAN country come from configuration. | One code for all markets (FRD §1.5, NFR-10). |
| R8 | Its own database (`account_service`), plain SQL migrations, never edit an applied file. | One database per service (2026-10-15). The same habit as Flyway. |
| R9 | No personal data in logs. | NFR-8. |

## Traps we noted

1. **The ledger code format.** The ledger accepts only `A–Z`, `0–9`, `:`, `_` and `-`, at most 100 characters. A lowercase UUID in `CUST:<id>:AVAILABLE` gets a `400`. Use upper case, or a shorter ID. This is why a consumer needs the contract (NST-36).
2. **`localhost` inside Docker Compose** means the container itself. `account-service` must call `http://ledger-service:8080`.
3. **A "temporary" customer header that stays forever.** Make a ticket now to remove it when Keycloak comes.
4. **A cached balance.** Never. Every balance answer is `no-store`.

## How three people work together

- **Same process:** FRD first, then tickets. One ticket, one branch, one PR. `NST-N` keys, a new Jira component `account-service`, "What I learned" in every PR.
- **Cross review in both directions:** Agshin or Ramin reviews the TypeScript PRs. The Node.js developer reviews every ledger PR that changes the API, as the real customer of that API.
- **The split of the Java tickets does not change.** The Node.js developer gets a new list.
- **Onboarding:** a short page in `docs/team/` for the Node.js developer: FRD §2.7, §3 and §8, the multi-market discussion, and this page.
- **One Compose file at the repository root** that starts `postgres`, `ledger-service` and `account-service`.

## First tickets (sketch, not in Jira)

1. **Skeleton:** NestJS, TypeScript strict, a health endpoint, a Dockerfile (multi-stage, not root), its own database in the shared Postgres container, one Compose file at the root.
2. **Open a bank account:** IBAN, ledger account, `PENDING → ACTIVE`, `Idempotency-Key`.
3. **Get one bank account** with the live balance.
4. **List my bank accounts**, and `404` for another customer's account.
5. **Errors and `traceId`:** the standard shape, `ACC` codes, the trace ID passed to the ledger.
6. **The ledger is slow or down:** timeout, retries with jitter, `503`. It ends with the **first failure drill between two services:** `docker pause ledger-service`, watch, fix, postmortem.
7. **Later:** a contract test with Pact. `account-service` writes down what it expects from the ledger, and the ledger build checks it. NST-36 parks contract tests "until `payment-service` exists"; `account-service` is an earlier and simpler first caller.

## The path after version 1

1. `account-service` (now, Phase 1).
2. `notification-service` (Phase 2, after Kafka): "money arrived" by e-mail (Mailpit locally) and push.
3. BFF for the web and mobile app, with GraphQL for reads (when an app or Keycloak arrives).
4. Later options: the `kyc-service` vendor adapter, the JSON face of the `card-processor-simulator`.

## Decisions to take

| # | Decision | Recommendation |
|---|---|---|
| A | The Node.js developer builds `account-service` in TypeScript. The money core stays in Java. | **Yes.** |
| B | NST-38 changes from "a shared Java library" to "a shared contract": the error shape in OpenAPI, plus one data file with the `NOS` codes. Each service implements it. | **Yes.** A jar cannot serve Node.js. Big API companies share the error model as a contract, not as code (Google defines it in a neutral format; Stripe in its OpenAPI file). |
| C | Framework: NestJS. | **Suggest it.** The developer decides. |
| D | Agshin (as BA, with Claude) writes a short `account-service` FRD before any ticket. | **Yes.** |

## Open questions

- Who is the customer before Keycloak? (Proposal: an ID in a temporary header.)
- Which made-up bank code goes into Nostro's IBANs?
- Which currencies? (The same list as NST-29.)
- Do Agshin and Ramin want one evening of TypeScript basics, so they can review the PRs?
