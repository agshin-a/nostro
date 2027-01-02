# Nostro — Target Architecture Blueprint

> **Shared web version:** https://claude.ai/artifact/MXJvfjXYnMjyRSL2VxYSxK. Team members can open it once the owner shares it from the page's Share menu.

> **Scope.** This document reviews the current Nostro architecture (from the Confluence export of 29 June 2026) and defines what to build instead. It covers the backend (Java), payments, security, infrastructure, compliance and AI features.
> **Context.** Nostro is a training project. Every decision below has two settings:
> - **Training mode:** cheap enough for a trainee team and sandbox budgets.
> - **Production mode:** what a licensed EU neobank would actually need.
>
> The architecture is the same in both modes; only the sizing and redundancy change.
>
> **Hosting constraint: free resources only.** This project runs on **free tiers**: Oracle Cloud Always Free, Cloudflare's free plan, GitLab, and free SaaS tiers (see [§10A](#10a-free-tier-deployment-default-for-this-project)). Every component is **cloud-neutral** (Postgres, the S3 API, the Kafka API, OIDC, OpenTelemetry), so the AWS design in §10 is the *production reference*: moving there later is a redeploy, not a rewrite.

---

## Table of contents

1. [Executive summary](#1-executive-summary)
2. [Current-state assessment](#2-current-state-assessment)
3. [Architecture principles](#3-architecture-principles)
4. [Target architecture](#4-target-architecture)
5. [Backend platform (Java)](#5-backend-platform-java)
6. [The money core: ledger](#6-the-money-core-ledger)
7. [Payments and transfers](#7-payments-and-transfers)
8. [Identity, SCA and security](#8-identity-sca-and-security)
9. [Data and messaging](#9-data-and-messaging)
10. [Infrastructure and DevOps](#10-infrastructure-and-devops)
    - 10A. [Free-tier deployment (default for this project)](#10a-free-tier-deployment-default-for-this-project)
11. [Observability and SRE](#11-observability-and-sre)
12. [Testing strategy](#12-testing-strategy)
13. [Regulatory and compliance map](#13-regulatory-and-compliance-map)
14. [Third-party integrations](#14-third-party-integrations)
15. [AI features and AI platform](#15-ai-features-and-ai-platform)
16. [Delivery roadmap](#16-delivery-roadmap)
17. [Architecture Decision Records to write](#17-architecture-decision-records-to-write)
18. [Appendix: tool catalogue](#18-appendix-tool-catalogue)

---

## 1. Executive summary

Nostro's feature list is a real bank's: accounts, transfers, cards, deposits, loans, budgeting, green finance and SME banking. Its current architecture is optimised for a low AWS bill. Several parts of the design are sound: Idempotency-Key on transfers, ISO 20022 messages, ISO 4217 validation, and separate read and write services. The foundations are missing:

- **No ledger:** there is no double-entry bookkeeping and no reconciliation.
- **No data resilience:** one database instance for all environments, with no backups and no recovery.
- **No regulatory design:** no KYC, AML, PSD2 strong customer authentication (SCA), DORA or PCI DSS handling.
- **Wrong location:** hosted in `us-east-1` for an EU (Polish) bank.
- **Duplicated platform:** a Go backend for web and a Java backend for mobile, with three separate authentication systems.

**The target:**

- **One Java 25 / Spring Boot 4 backend**, built as a **modular monolith** with Spring Modulith. Only the **Ledger** and **Payments Orchestrator** are separate services.
- **An append-only double-entry ledger** as the single source of truth for money.
- **Temporal workflows** for every payment, with explicit compensating steps.
- **Transactional outbox → Kafka** as the only asynchronous backbone.
- **Keycloak** as the single identity provider, with passkeys and device binding for SCA.
- **Free, cloud-neutral hosting:** k3s on Oracle Cloud Always Free (EU region) behind Cloudflare, with Postgres (CloudNativePG) backed up to Cloudflare R2, all at zero cost (§10A). AWS eu-central-1, across multiple availability zones, remains the production reference (§10).
- **OpenTelemetry** end to end, with service-level objectives (SLOs) on payment success rate.
- **AI features** added through a governed AI gateway: Claude on Amazon Bedrock (EU), with PII redaction, read-only tools, human confirmation plus SCA for any money movement, and an audit trail. This design is compatible with the EU AI Act.

---

## 2. Current-state assessment

### 2.1 What the current design gets right

| Practice | Where | Keep? |
|---|---|---|
| `Idempotency-Key` (UUID) on money transfers, with retries that reuse the key and a `400 MISSING_IDEMPOTENCY_KEY` error when it's missing | Epic 5 transfers | **Keep**, and enforce it on every POST that has side effects |
| ISO 20022 `pacs.008` (payment) and `pacs.002` (status report) for incoming transfers | Epic 5 | **Keep**, and extend it to outgoing payments and `camt.053`/`camt.054` statements |
| ISO 4217 currency validation | NFR-COMP-3 | **Keep** |
| Separate command and query services, with `version` columns for optimistic locking | Java schemas | **Keep the idea.** Implement it as modules inside the monolith instead of separate services |
| `events` table with a full JSON payload | Java schemas | **Evolve** it into a real transactional outbox |
| Rate limiting, TLS 1.2+, masked audit logs, pagination (page size 20) | NFRs | **Keep** |
| Terraform/Terragrunt, GitLab CI, ECS Fargate | DevOps | **Keep.** These are good, standard choices |

### 2.2 Gaps, ordered by severity

| # | Gap | Evidence | Risk | Fix (section) |
|---|---|---|---|---|
| G1 | No ledger and no reconciliation | "ledger": 0 mentions, "reconcil": 0 | Balances drift; you can't audit where money went | §6 |
| G2 | One `t4g.small` RDS instance shared by dev, pre-prod and prod. **Backups: No, Recovery: No** | Architecture p.45 | Permanent data loss | §9, §10 |
| G3 | Region `us-east-1` | p.44 | GDPR and data residency; KNF (Polish regulator) expectations | §10 |
| G4 | Services shut down 12 hours a day and on weekends | p.40 | Instant SEPA payments and card authorisations run 24/7 | §10 |
| G5 | Two backends for the same bank (Go Fiber for web, Java Spring for mobile), about 28 containers | pp.20, 915 | Every business rule is written twice and drifts; high operating cost | §4, §5 |
| G6 | Three authentication systems: Cognito + Lambda authorizer, a Java auth service, a Go registration service | pp.36, 921, 968 | Large attack surface; no single SCA model | §8 |
| G7 | User stories allow copying the full card number (PAN) **and CVV** | BA user stories | PCI DSS violation (storing the CVV is forbidden) | §8.5 |
| G8 | Schemas inherited from an unrelated project: "resident of Russia", `security_answer varchar(50)` in plain text, `mobile_phone varchar(10)`, `double precision` interest rates, `text` primary keys everywhere | pp.957–962 | Wrong domain model, a leakable secret, floating-point errors in money calculations | §6, §9 |
| G9 | Three messaging systems (Kafka, SNS/SQS, EventBridge), no outbox, no sagas | pp.20, 39 | Lost or duplicated events; failures leave transfers half-done | §7, §9 |
| G10 | No KYC, AML, PSD2, DORA or AI Act design | KYC: 2 mentions, PSD2: 0, DORA: 0 | Blocks a banking licence | §13 |
| G11 | Monitoring is CloudWatch only (the architecture says "no Grafana", but DevOps runs one), no tracing, a shared DB admin account, a NAT *instance*, no WAF or CDN | pp.40, 917, 920 | A payment that fails across services can't be debugged; no least-privilege access | §10, §11 |
| G12 | "No tests during development" is listed as an accepted risk | Risk register | Regressions in code that moves money | §12 |
| G13 | Operational secrets in the wiki (AWS account ID, DB host, internal IPs, shared admin username) | DevOps pages | Makes an attack easier (reconnaissance) | §8.6 |

---

## 3. Architecture principles

1. **The ledger is the truth.** Every balance is derived from immutable, balanced journal entries. No code writes `UPDATE balance = balance - x` outside the ledger.
2. **Every operation that changes money is idempotent,** and every step can be retried safely.
3. **Every multi-step process is an explicit workflow** with defined compensating steps. There are no hidden state changes inside cron jobs.
4. **A state change and its event are written in the same transaction** (outbox pattern).
5. **One language, one identity provider, one message broker.** Complexity has to earn its place.
6. **A modular monolith first.** Split a module into its own service only when scaling, isolation or compliance requires it.
7. **Secure and compliant by design:** encryption everywhere, least-privilege access, SCA on sensitive actions, EU data residency.
8. **Observable by default:** every request carries a trace ID from the mobile tap to the ledger posting.
9. **AI assists and never decides money movement.** Numbers come from code; the model only explains them, and a human confirms any action.
10. **Contracts first:** OpenAPI and AsyncAPI specs are written before code, and contract tests enforce them.

---

## 4. Target architecture

### 4.1 System context

```mermaid
flowchart LR
  subgraph Customers
    M[Mobile apps iOS/Android]
    W[Web app React]
  end
  subgraph Staff
    BO[Back-office / Compliance console]
  end
  EF[(Nostro Platform)]
  M --> EF
  W --> EF
  BO --> EF
  EF <--> KYC[KYC provider<br/>Sumsub/Onfido/Veriff]
  EF <--> AML[AML screening<br/>ComplyAdvantage]
  EF <--> CARD[Card issuer-processor<br/>Enfuce/Marqeta/Thredd]
  EF <--> RAILS[Payment rails<br/>SEPA SCT/Inst, Elixir, BLIK<br/>via sponsor bank]
  EF <--> OB[Open Banking TPPs<br/>PSD2 / PolishAPI]
  EF <--> LLM[LLM: Claude on Amazon Bedrock EU]
  EF --> NOTIF[Push/SMS/Email<br/>FCM, APNs, SES, SMS gateway]
  EF --> DWH[(Analytics warehouse)]
```

### 4.2 Container view

```mermaid
flowchart TB
  subgraph Edge
    CF[CloudFront + WAF + Shield]
    APIGW[API Gateway / ALB]
  end
  subgraph Channels
    BFFM[Mobile BFF]
    BFFW[Web BFF]
    BFFO[Back-office BFF]
  end
  subgraph Core["Core Banking — Spring Modulith (one deployable)"]
    CUS[customer / onboarding]
    ACC[accounts]
    CRD[cards]
    DEP[deposits]
    LOA[loans]
    INS[insights / budgeting]
    NOT[notifications]
    HIS[operation history — read model]
    SRC[search — back-office read model]
  end
  PAY[Payments Orchestrator<br/>Temporal workers]
  LED[Ledger Service]
  AIG[AI Gateway]
  IDP[Keycloak]
  subgraph Data
    PG[(Aurora PostgreSQL<br/>schema per module)]
    LPG[(Ledger DB<br/>isolated cluster)]
    RED[(ElastiCache Valkey)]
    KAF[[Kafka MSK / Redpanda]]
    S3[(S3 + Object Lock)]
    TMP[(Temporal)]
    OS[(OpenSearch<br/>back-office search only)]
  end
  CF --> APIGW --> BFFM & BFFW & BFFO
  BFFM & BFFW & BFFO --> Core
  BFFM & BFFW --> AIG
  Core --> PAY --> LED
  Core --> LED
  PAY --> TMP
  Core --> PG
  LED --> LPG
  Core & PAY & LED -. outbox/CDC .-> KAF
  KAF --> HIS & NOT & INS & SRC
  SRC --> OS
  APIGW -. JWT validation .-> IDP
  AIG --> Core
```

**Why this shape:**

- **BFF (Backend for Frontend):** one thin API layer per channel. It shapes the payloads each channel needs; no business logic lives there. This removes the need for separate Go and Java backends.
- **Core modular monolith:** module boundaries are enforced at build time by Spring Modulith and ArchUnit. Any module can later be extracted into its own service with little effort.
- **Ledger is a separate service with its own database cluster:** it has the strictest correctness, audit and access-control requirements, and gets its own blast radius.
- **Payments Orchestrator is separate:** payments need 24/7 availability, are long-running, and depend on external networks.
- **Search is a read model, not a database of record:** the `search` module copies searchable fields from Kafka events into OpenSearch for the back-office console only (§9.4). No money path depends on it.

### 4.3 Module map (mapping the current services onto the target)

| Current service(s) | Target module |
|---|---|
| user-registration, sign-up, authorization, OTP | **Keycloak** + `customer/onboarding` module |
| user-command, user-query, bank-clients | `customer` |
| Product Service (accounts, deposits, insurance) | `accounts`, `deposits` |
| cards-command, cards-query | `cards` (integrates with the card issuer) |
| credits-command, credits-query | `loans` |
| Payment Service (payments + transfers) | **Payments Orchestrator** + **Ledger** |
| Operation History Service | `history` (read model built from Kafka events) |
| Notification Service + chat | `notifications` + an external chat/AI support tool |
| Reporting Service | Warehouse and BI (off the transactional path) |
| Information Service, bank-info | `reference-data` (exchange rates, branches, holidays) |
| config-server, Eureka, Spring gateway | **Removed.** Replaced by ECS Service Connect, AppConfig and API Gateway |

---

## 5. Backend platform (Java)

### 5.1 Stack

| Concern | Choice | Notes |
|---|---|---|
| Language | **Java 25 LTS** (21 minimum) | Records, sealed types, pattern matching, **virtual threads** |
| Framework | **Spring Boot 4.x** (3.5 if a library lags behind) | Spring Framework 7, Jakarta EE 11 |
| Modularity | **Spring Modulith** | Module boundaries, event publication registry (outbox), generated module docs |
| Architecture tests | **ArchUnit** | e.g. "`cards` must not access `ledger` internals" |
| Persistence | **Spring Data JPA** for aggregates; **jOOQ** for the ledger and reporting SQL | Use explicit SQL wherever money is involved |
| Migrations | **Flyway** | One migration folder per module schema |
| Money | Your own `Money` value object (`long` minor units + `Currency`), or JSR 354 Moneta | **Never** `double` or `float` |
| Validation | Jakarta Bean Validation + domain invariants | IBAN (checksum), BIC, ISO 4217 |
| Resilience | **Resilience4j** | Circuit breaker, bulkhead, timeouts for every external call |
| Workflows | **Temporal Java SDK** | Payment sagas, onboarding, loan origination |
| Messaging | Spring Kafka + Spring Modulith event externalization | CloudEvents envelope |
| API | springdoc-openapi, **API-first** (openapi-generator) | RFC 9457 Problem Details for errors |
| Security | Spring Security OAuth2 Resource Server | JWT from Keycloak, scopes plus ABAC checks |
| Observability | Micrometer + **OpenTelemetry** Java agent | Traces, metrics, logs correlated by `trace_id` |
| ISO 20022 | **Prowide ISO 20022** | Parse and build `pacs`, `pain` and `camt` messages |
| Mapping | MapStruct | Keep domain objects separate from API DTOs |
| Build | Gradle (Kotlin DSL) or Maven; **Jib** for container images | Distroless or Chainguard base images |
| AI | **Spring AI** (Bedrock / Anthropic support) | Only inside the AI Gateway |

### 5.2 Package layout (Spring Modulith)

```
com.nostro
├── NostroApplication.java
├── customer/           # public API: CustomerApi, events: CustomerVerified
│   ├── internal/       # entities, repositories, services (not visible to other modules)
│   └── package-info.java  (@ApplicationModule(allowedDependencies = {"shared"}))
├── accounts/
├── cards/
├── deposits/
├── loans/
├── payments/           # client for the Payments Orchestrator (Temporal)
├── ledger/             # client for the Ledger service
├── insights/
├── notifications/
├── history/
├── search/             # back-office search read model: PostgreSQL first, OpenSearch later (§9.4)
└── shared/             # Money, Iban, Bic, CorrelationId, error model
```

### 5.3 Core building blocks

**Money value object**

```java
public record Money(long minor, Currency currency) implements Comparable<Money> {
    public Money {
        Objects.requireNonNull(currency);
    }
    public static Money of(BigDecimal amount, String iso4217) {
        var c = Currency.getInstance(iso4217);               // fails on non-ISO codes (NFR-COMP-3)
        var scaled = amount.setScale(c.getDefaultFractionDigits(), RoundingMode.UNNECESSARY);
        return new Money(scaled.movePointRight(c.getDefaultFractionDigits()).longValueExact(), c);
    }
    public Money plus(Money o)  { same(o); return new Money(Math.addExact(minor, o.minor), currency); }
    public Money minus(Money o) { same(o); return new Money(Math.subtractExact(minor, o.minor), currency); }
    public boolean isPositive() { return minor > 0; }
    private void same(Money o) {
        if (!currency.equals(o.currency)) throw new CurrencyMismatchException(currency, o.currency);
    }
    @Override public int compareTo(Money o) { same(o); return Long.compare(minor, o.minor); }
}
```

**Idempotency (a servlet filter plus a persistent store)**

```java
@Component
@RequiredArgsConstructor
public class IdempotencyFilter extends OncePerRequestFilter {
    private final IdempotencyStore store;   // Valkey for in-flight locks + Postgres for durable responses

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        if (!isMutating(req)) { chain.doFilter(req, res); return; }
        String key = req.getHeader("Idempotency-Key");
        if (key == null || !UuidV4.isValid(key)) { problem(res, 400, "MISSING_IDEMPOTENCY_KEY"); return; }

        var cached = new ContentCachingRequestWrapper(req);
        String scope = principalId(req) + ":" + req.getMethod() + ":" + req.getRequestURI() + ":" + key;
        String fingerprint = sha256(cached);                   // same key + different body => 422

        switch (store.begin(scope, fingerprint, Duration.ofHours(24))) {
            case Replay r        -> r.writeTo(res);             // return the stored response unchanged
            case InFlight i      -> problem(res, 409, "REQUEST_IN_PROGRESS");
            case BodyMismatch m  -> problem(res, 422, "IDEMPOTENCY_KEY_REUSED");
            case Started s       -> {
                var wrapped = new ContentCachingResponseWrapper(res);
                chain.doFilter(cached, wrapped);
                store.complete(scope, wrapped.getStatus(), wrapped.getContentAsByteArray());
                wrapped.copyBodyToResponse();
            }
        }
    }
}
```

**Outbox using Spring Modulith (the event commits in the same transaction as the state change)**

```java
@Service
@RequiredArgsConstructor
class AccountService {
    private final AccountRepository accounts;
    private final ApplicationEventPublisher events;

    @Transactional
    public AccountId open(CustomerId customer, Currency ccy) {
        var acc = accounts.save(Account.open(customer, ccy));
        events.publishEvent(new AccountOpened(acc.id(), customer, ccy)); // stored in event_publication table
        return acc.id();
    }
}

// Externalised to Kafka automatically after commit:
@Externalized("accounts.account-opened.v1::#{#this.accountId()}")
record AccountOpened(AccountId accountId, CustomerId customerId, Currency currency) {}
```

### 5.4 API standards

- Paths: `/api/v1/{resource}`. Don't put service names in public paths (the current design uses `/api/v1/account-service/...`; drop the `account-service` part).
- Errors: **RFC 9457 Problem Details** with a stable `code` field (`INSUFFICIENT_FUNDS`, `LIMIT_EXCEEDED`, `SCA_REQUIRED`).
- Amounts on the wire: `{"value": "350.00", "currency": "PLN"}`. The value is a **string** so JavaScript never rounds it through floating point.
- Pagination: cursor-based for transaction history (so results stay stable while new transactions arrive), page-based for small lists.
- Dates and times: ISO 8601 in UTC; the client displays local time.
- Every request carries a W3C `traceparent` header; every response returns the trace-id part in `X-Trace-Id` (NST-7).

---

## 6. The money core: ledger

### 6.1 Model

A **double-entry ledger**. Every business event (transfer, fee, interest, card authorisation) becomes a **journal entry** with at least two **postings** whose debits equal their credits. Entries are **append-only**: corrections are made with a *reversal entry*, never by UPDATE or DELETE.

The chart of accounts (simplified):

| Ledger account | Type | Purpose |
|---|---|---|
| `CUST:{accountId}:AVAILABLE` | Liability | Money the bank owes the customer |
| `CUST:{accountId}:HELD` | Liability | Funds reserved for pending payments or card authorisations |
| `BANK:SETTLEMENT:SEPA:{ccy}` | Asset | Position at the settlement or sponsor bank |
| `BANK:SETTLEMENT:ELIXIR:PLN` | Asset | Elixir clearing position |
| `BANK:SUSPENSE:{ccy}` | Asset/Liability | Unmatched items waiting for reconciliation |
| `BANK:INCOME:FEES:{ccy}` | Income | Fee revenue |
| `BANK:EXPENSE:INTEREST:{ccy}` | Expense | Interest paid on deposits |
| `BANK:LOANS:PRINCIPAL:{ccy}` | Asset | Outstanding loan principal |

### 6.2 Schema (PostgreSQL)

```sql
CREATE TABLE ledger_account (
  id           UUID PRIMARY KEY,
  code         TEXT NOT NULL UNIQUE,
  type         TEXT NOT NULL CHECK (type IN ('ASSET','LIABILITY','EQUITY','INCOME','EXPENSE')),
  currency     CHAR(3) NOT NULL,
  normal_side  CHAR(1) NOT NULL CHECK (normal_side IN ('D','C')),
  allow_negative BOOLEAN NOT NULL DEFAULT FALSE,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE journal_entry (
  id              UUID PRIMARY KEY,
  idempotency_key TEXT NOT NULL UNIQUE,
  business_type   TEXT NOT NULL,            -- TRANSFER_INTERNAL, SEPA_OUT, CARD_AUTH, FEE, REVERSAL...
  business_ref    TEXT NOT NULL,            -- transferId, authId...
  reverses_id     UUID REFERENCES journal_entry(id),
  effective_date  DATE NOT NULL,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  metadata        JSONB NOT NULL DEFAULT '{}'
);

CREATE TABLE posting (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  entry_id      UUID NOT NULL REFERENCES journal_entry(id),
  account_id    UUID NOT NULL REFERENCES ledger_account(id),
  side          CHAR(1) NOT NULL CHECK (side IN ('D','C')),
  amount_minor  BIGINT NOT NULL CHECK (amount_minor > 0),
  currency      CHAR(3) NOT NULL
);
CREATE INDEX ON posting (account_id, id);

-- Current balance, updated in the SAME transaction as the postings
CREATE TABLE account_balance (
  account_id    UUID PRIMARY KEY REFERENCES ledger_account(id),
  balance_minor BIGINT NOT NULL DEFAULT 0,
  last_posting  BIGINT NOT NULL DEFAULT 0,
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Invariant: each entry balances per currency (checked at commit time)
CREATE FUNCTION check_entry_balanced() RETURNS trigger AS $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM posting WHERE entry_id = NEW.entry_id
    GROUP BY currency
    HAVING SUM(CASE side WHEN 'D' THEN amount_minor ELSE -amount_minor END) <> 0
  ) THEN RAISE EXCEPTION 'Unbalanced journal entry %', NEW.entry_id; END IF;
  RETURN NULL;
END $$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER posting_balanced
  AFTER INSERT ON posting DEFERRABLE INITIALLY DEFERRED
  FOR EACH ROW EXECUTE FUNCTION check_entry_balanced();

-- Immutability: the application role can only INSERT
REVOKE UPDATE, DELETE ON journal_entry, posting FROM ledger_app;
```

### 6.3 Posting algorithm (Java, jOOQ)

```java
@Transactional(isolation = Isolation.READ_COMMITTED)
public EntryId post(PostingRequest req) {
    // 1. Idempotency: the same key returns the existing entry
    var existing = dsl.selectFrom(JOURNAL_ENTRY).where(JOURNAL_ENTRY.IDEMPOTENCY_KEY.eq(req.key())).fetchOptional();
    if (existing.isPresent()) return new EntryId(existing.get().getId());

    // 2. Lock the affected balances in a fixed order (sorted by id) to avoid deadlocks
    var ids = req.legs().stream().map(Leg::accountId).distinct().sorted().toList();
    var balances = dsl.selectFrom(ACCOUNT_BALANCE).where(ACCOUNT_BALANCE.ACCOUNT_ID.in(ids))
                      .orderBy(ACCOUNT_BALANCE.ACCOUNT_ID).forUpdate().fetchMap(ACCOUNT_BALANCE.ACCOUNT_ID);

    // 3. Business invariants (no overdraft unless the account allows it)
    var deltas = req.signedDeltasByAccount();
    deltas.forEach((acc, delta) -> {
        long next = balances.get(acc).getBalanceMinor() + delta;
        if (next < 0 && !accounts.allowsNegative(acc)) throw new InsufficientFundsException(acc);
    });

    // 4. Append the entry and postings, then update the balances; the deferred trigger checks balance at commit
    var entryId = UUID.randomUUID();
    dsl.insertInto(JOURNAL_ENTRY).set(/* ... */).execute();
    req.legs().forEach(l -> dsl.insertInto(POSTING).set(/* ... */).execute());
    deltas.forEach((acc, d) -> dsl.update(ACCOUNT_BALANCE)
        .set(ACCOUNT_BALANCE.BALANCE_MINOR, ACCOUNT_BALANCE.BALANCE_MINOR.plus(d)).where(ACCOUNT_BALANCE.ACCOUNT_ID.eq(acc)).execute());

    // 5. Outbox event in the same transaction
    outbox.add(new LedgerEntryPosted(entryId, req.businessRef(), req.legs()));
    return new EntryId(entryId);
}
```

**Frequently used accounts.** Bank settlement accounts receive postings constantly, so locking them for every transfer creates contention. Split them into N sub-accounts (sharding), or skip balance locking for internal accounts that are allowed to go negative.

**Scale path.** When throughput goes beyond a few thousand transfers per second, move the ledger engine to **TigerBeetle**, which has a Java client. Keep the same API contract so nothing else changes.

### 6.4 Available balance and holds

`available = balance(AVAILABLE)`. When a payment starts, the system moves the amount **AVAILABLE → HELD**. When it settles, it moves **HELD → SETTLEMENT**. If it fails, it moves **HELD → AVAILABLE**. Every state is therefore visible in the ledger and can be reconstructed from it.

### 6.5 Reconciliation (daily and intraday)

1. Import statements from the sponsor bank or payment network (`camt.053` end-of-day, `camt.054` intraday).
2. Match each statement line to a ledger posting by `end_to_end_id` and amount.
3. Unmatched items are posted to `SUSPENSE` and create a case in the back-office console.
4. Check that the ledger totals match the settlement statement per currency, and raise an alert on any difference.
5. Run an internal check nightly: the sum of all postings is 0, and `account_balance` equals the sum of that account's postings.

---

## 7. Payments and transfers

### 7.1 Transfer types (from Epic 5)

| Type | Route | Settlement |
|---|---|---|
| `INTERNAL_OWN` (between the user's own accounts) | Ledger only | Instant |
| `INTERNAL_BANK` (to another Nostro customer) | Ledger only | Instant |
| `SEPA_SCT` / `SEPA_INST` (EUR) | Sponsor bank / CSM | Next business day / within 10 s |
| `ELIXIR` / `EXPRESS_ELIXIR` (PLN) | Sponsor bank / KIR | Clearing sessions / instant |
| `INCOMING` | Webhook with `pacs.008` → credit the account | — |
| `BLIK` (phone number payments) | BLIK provider | Instant |

### 7.2 State machine

```mermaid
stateDiagram-v2
  [*] --> RECEIVED
  RECEIVED --> REJECTED: validation failed
  RECEIVED --> AWAITING_SCA: amount/risk requires SCA
  AWAITING_SCA --> RECEIVED: SCA ok
  AWAITING_SCA --> CANCELLED: SCA failed/timeout
  RECEIVED --> FUNDS_HELD: hold posted
  FUNDS_HELD --> SCREENING
  SCREENING --> ON_HOLD_REVIEW: AML/fraud alert
  ON_HOLD_REVIEW --> SUBMITTED: analyst approves
  ON_HOLD_REVIEW --> RELEASED: analyst rejects
  SCREENING --> SUBMITTED: clear
  SUBMITTED --> SETTLED: pacs.002 ACCP/ACSC
  SUBMITTED --> RELEASED: pacs.002 RJCT
  SETTLED --> COMPLETED
  SETTLED --> RETURNED: pacs.004 return
  RELEASED --> [*]
  COMPLETED --> [*]
  RETURNED --> [*]
```

### 7.3 Temporal workflow (Java)

```java
@WorkflowInterface
public interface OutgoingTransferWorkflow {
    @WorkflowMethod TransferResult execute(TransferCommand cmd);
    @SignalMethod  void analystDecision(ReviewDecision decision);
    @QueryMethod   TransferStatus status();
}

public class OutgoingTransferWorkflowImpl implements OutgoingTransferWorkflow {
    private final LedgerActivities ledger = Workflow.newActivityStub(LedgerActivities.class, LEDGER_OPTS);
    private final RiskActivities risk     = Workflow.newActivityStub(RiskActivities.class, RISK_OPTS);
    private final RailActivities rail     = Workflow.newActivityStub(RailActivities.class, RAIL_OPTS);
    private TransferStatus status = TransferStatus.RECEIVED;
    private ReviewDecision decision;

    @Override
    public TransferResult execute(TransferCommand cmd) {
        var saga = new Saga(new Saga.Options.Builder().setParallelCompensation(false).build());
        try {
            ledger.hold(cmd);                                  saga.addCompensation(ledger::releaseHold, cmd);
            status = TransferStatus.FUNDS_HELD;

            var verdict = risk.screen(cmd);                   // sanctions + fraud score + limits
            if (verdict.needsReview()) {
                status = TransferStatus.ON_HOLD_REVIEW;
                Workflow.await(Duration.ofHours(24), () -> decision != null);
                if (decision == null || !decision.approved()) throw new TransferRejected("REVIEW_REJECTED");
            }

            var ack = rail.submit(cmd);                        // builds pacs.008, idempotent by endToEndId
            status = TransferStatus.SUBMITTED;
            var outcome = rail.awaitStatus(ack);               // pacs.002 via webhook -> signal, or polling
            if (!outcome.accepted()) throw new TransferRejected(outcome.reasonCode());

            ledger.settle(cmd);                                // HELD -> SETTLEMENT
            status = TransferStatus.COMPLETED;
            return TransferResult.completed(cmd.transferId());
        } catch (TransferRejected e) {
            saga.compensate();                                 // HELD -> AVAILABLE
            status = TransferStatus.RELEASED;
            return TransferResult.rejected(cmd.transferId(), e.code());
        }
    }
    // signal/query methods omitted
}
```

**Rules:**

- The workflow ID is the `transferId`, so starting the same transfer twice is rejected by Temporal.
- Every activity is idempotent. The `endToEndId` is used as the deduplication key towards the payment network.
- Timeouts, retry policies and non-retryable errors (`INSUFFICIENT_FUNDS`, `INVALID_IBAN`) are declared explicitly on each activity.

### 7.4 Verification of Payee (VoP) and scam prevention

- The EU **Instant Payments Regulation** requires **Verification of Payee**: before paying, check that the payee's name matches the IBAN. This has applied in the euro area since October 2025; non-euro member states such as Poland have later deadlines. Build it in from the start.
- Show the result in the app as **Match / Close match ("did you mean Anna Kowalska?") / No match**. Add friction before the user can confirm a No match.
- Add sending limits (per transfer, per day, and for new payees), plus a **cooling-off period for new payees** on high amounts. The AI scam warnings in §15 plug into this step.

### 7.5 Incoming payments

`POST /api/v1/transfers/inbound` (ISO 20022 XML) is processed as follows:

1. Validate the XML against the schema and check the sender's signature (mTLS plus a signed payload).
2. Deduplicate by `MsgId` and `EndToEndId`.
3. Screen the payer (sanctions).
4. Post the ledger entry `SETTLEMENT → CUST:AVAILABLE`.
5. Reply with `pacs.002`.
6. Publish `TransferReceived` for push notifications and the history view.

---

## 8. Identity, SCA and security

### 8.1 One identity provider: Keycloak

| Need | How |
|---|---|
| Customer login (mobile and web) | OIDC Authorization Code + **PKCE**. Mobile uses AppAuth with the system browser or native passkeys |
| SCA (PSD2 two-factor rule) | Two of three factors: **possession** (device-bound key in the phone's secure hardware: Secure Enclave on iOS, StrongBox/Keystore on Android), **inherence** (biometric that unlocks the key), **knowledge** (PIN) |
| Passkeys | WebAuthn/FIDO2 for web and mobile, which also resists phishing |
| Signing a transaction ("dynamic linking") | The server sends a challenge containing `amount + payee + nonce`, the device signs it, and the server verifies the signature before the payment is released |
| Tokens | Access token lifetime 5 minutes, refresh tokens rotated on every use with reuse detection, **DPoP** or mTLS token binding for mobile |
| Staff access | A separate Keycloak realm, SSO with MFA required, roles (`support`, `compliance`, `ops`), plus the four-eyes principle for sensitive actions |
| Third-party providers (TPPs) under PSD2 | A separate API with eIDAS certificate (QWAC) validation, and consent management |

**Removed:** Cognito, the Lambda authorizer, the Java authorization service, the Go registration service, and "security question / answer" (it is not a valid authentication factor, and it was stored in plain text).

### 8.2 Session and device

- Device registration at onboarding: generate a key pair in hardware and register the public key with the device ID.
- App integrity: **Play Integrity API** on Android and **App Attest** on iOS, checked on login and on sensitive calls.
- Log the user out after 5 minutes of inactivity (the backlog left this timeout to a separate user story).
- A "Devices" screen in settings so the user can revoke devices remotely.

### 8.3 Authorization

- Coarse-grained: token scopes (`accounts:read`, `payments:write`).
- Fine-grained: **ownership checks in the domain layer** (`account.ownerId == principal.customerId`). This prevents insecure direct object reference (IDOR) attacks, a common source of fintech breaches.
- Optional: **OpenFGA** or **Cedar** for shared ownership (household accounts, SME users with roles such as maker/checker).

### 8.4 Data protection

| Data | Protection |
|---|---|
| Everything at rest | KMS encryption (Aurora, S3, EBS, MSK) |
| Personal data (national ID number/PESEL, document numbers, date of birth, address) | **Field-level encryption** (AWS Encryption SDK, envelope encryption with per-domain KMS keys) plus a blind index (HMAC) where search is needed |
| Passwords / PINs | Never stored by Nostro; handled by Keycloak (argon2/bcrypt) or kept on the device |
| Back-office search index (§9.4) | Holds only the fields analysts search on. Names are readable there, so the index gets the same network zone, encryption at rest and access roles as the core database; national ID and document numbers are **never** indexed in clear (blind index only) |
| Logs | Structured logs, masking at the logger level (IBAN → `PL61****1287`), no request bodies logged for sensitive endpoints |
| Backups | Encrypted, copied to a second region (eu-west-1), S3 Object Lock for audit data |

### 8.5 Cards and PCI DSS

- **Never store, process or transmit the full card number or the CVV in Nostro systems.** Use the card issuer's **secure card-display SDK or iframe**, which renders card details directly from the issuer into a sandboxed view. The "copy card number / CVV" user story is implemented inside that view.
- Nostro stores only the **card token**, the last 4 digits, the expiry month and year, and the card status.
- Card controls (freeze, limits, allow online or contactless payments, merchant categories) go through the issuer's API. Authorisation webhooks create **HELD** postings in the ledger.
- Result: your PCI scope shrinks to SAQ-A-like requirements.
- **Update 2026-12-18 (proposal):** the detailed cards plan is in `docs/discussions/2026-12-18-cards-and-card-processors.md`: Pismo added as an example processor, two-phase holds in the ledger, a `card-processor-simulator` with a JSON face and an ISO 8583 face (jPOS) in its own PCI zone, and the build order by phase (epic E7).

### 8.6 Secure SDLC and operations

- Secrets: **AWS Secrets Manager with automatic rotation**. Nothing in GitLab variables except OIDC role ARNs. **Nothing in the wiki.**
- CI authenticates to AWS with **OIDC**, so there are no long-lived access keys.
- Database access: **IAM database authentication** with personal, time-limited, read-only access by default, through SSM Session Manager. **The shared `nostro_admin` account is removed.**
- Pipeline checks: Semgrep (code), gitleaks (secrets), Trivy (container and IaC scanning), OWASP ZAP (live app scanning), Renovate (dependency updates), SBOM generation (Syft) and image signing (Cosign).
- Mobile: certificate pinning with a backup pin, root/jailbreak and tamper detection (freeRASP), no sensitive data in logs or screenshots (`FLAG_SECURE`, blur in the iOS app switcher).
- Threat model per epic (STRIDE), and an annual penetration test (in production mode).

---

## 9. Data and messaging

### 9.1 Databases

| Store | Use | Training mode | Production mode |
|---|---|---|---|
| **Aurora PostgreSQL** (core) | One schema per module, one DB role per module | Aurora Serverless v2 (0.5–2 ACU), single AZ, **PITR on, 7 days** | Multi-AZ, PITR 35 days, cross-region snapshot copy |
| **Aurora PostgreSQL** (ledger) | Isolated cluster | Separate database in the same cluster | Separate cluster, dedicated KMS key |
| **ElastiCache Valkey** | Idempotency locks, rate limiting, OTP/SCA challenges, quote cache (NFR-PERF-5) | Single node | Cluster mode, Multi-AZ |
| **S3** | KYC documents, statements, receipts; audit archive with Object Lock | Standard | + Object Lock (compliance mode), lifecycle rules to Glacier |
| **Temporal** persistence | Workflow state | Temporal dev server / docker | Temporal Cloud (EU) or self-hosted on Aurora |
| **OpenSearch** (from phase 7) | Back-office search read model only: customers, transactions and cases across the whole bank (§9.4). Never a source of truth | PostgreSQL full-text + `pg_trgm` first; then one small node, started on demand | Amazon OpenSearch Service, Multi-AZ, private subnets, dedicated KMS key |
| DynamoDB | **Dropped.** Nothing in the design needs it | — | — |

**Schema hygiene** (fixing the inherited schemas):

- `UUID` primary keys (generated with UUIDv7 so they sort by time); no `text` IDs.
- Phone numbers in **E.164** format (`varchar(16)`), validated with libphonenumber.
- Interest rates as `NUMERIC(9,6)`, amounts as `BIGINT` minor units or `NUMERIC(19,4)`.
- Remove the "resident of Russia" field, the security question and answer, and the Moscow-specific data; model tax residency with an ISO 3166 country code.
- `created_at` / `updated_at` on every table in `timestamptz`; soft deletes only where the GDPR retention policy allows it.

### 9.2 Kafka (the only broker)

- **Amazon MSK Serverless** (production) or a single **Redpanda** container (training).
- Events use the **CloudEvents 1.0** envelope; payload schemas are Avro or JSON Schema, managed in a schema registry (Glue Schema Registry or Apicurio).
- Topic naming: `{domain}.{event}.v{n}`, for example `payments.transfer-completed.v1` or `ledger.entry-posted.v1`.
- Partition key: the aggregate ID (`accountId`), so events for one account stay in order.
- Consumers are idempotent: an `inbox` table keyed by event ID, so a duplicate delivery is harmless.
- **Change data capture from the ledger with Debezium** (production), so every posting reliably reaches the history, insights and warehouse consumers.
- SNS/SQS remains only for AWS-native fan-out (for example SES bounce notifications). EventBridge remains only for schedules.

### 9.3 Analytics

The pipeline is Kafka → S3 (Iceberg tables) → Athena, or Snowflake/BigQuery if the organisation already uses one. Use **dbt** for models and Metabase or QuickSight for BI.

The analytics pipeline never queries the transactional databases directly. This replaces the current "Reporting Service".

### 9.4 Search

**Decision:** PostgreSQL handles search everywhere except one place. The **back-office and compliance console** gets a dedicated search engine, **OpenSearch**, as a read model.

**Where each kind of search runs:**

| Search need | Engine | Why |
|---|---|---|
| A customer searching their own transactions | PostgreSQL (indexes, full-text, `pg_trgm`) | Small data set, always filtered by account first |
| Customer lookup by national ID or document number | PostgreSQL blind index (§8.4) | Exact match on encrypted fields |
| **Back-office: customers, transactions and cases across the whole bank**, with partial and misspelt input | **OpenSearch** | Cross-customer, fuzzy, multi-field, ranked search over millions of rows |
| Merchant-name matching for categorisation (AI-1) | PostgreSQL `pg_trgm`; move to OpenSearch only if the dictionary outgrows it | Fuzzy lookup against a small dictionary |
| "Similar past cases" for the analyst co-pilot (AI-7) | `pgvector`; OpenSearch hybrid search is the later option | Small corpus |
| Sanctions and PEP screening | The AML vendor (§14) | The vendor owns the fuzzy matching and the lists |
| Verification of Payee | PostgreSQL | One account looked up by IBAN, one name compared |
| Logs | Loki (§11) | Label-indexed, far cheaper than a full-text log stack |

**Why the back office needs it:** AML rules require alerts to be investigated and records kept for five years (§13). An analyst who can type a fragment of a name, an IBAN or a payment reference and see every related customer, transfer and case closes an alert in minutes instead of asking for hand-written SQL. Support agents gain the same way.

**How it's built:**

```mermaid
flowchart LR
  SVC[Core / Ledger / Payments] -- outbox --> KAF[[Kafka]]
  KAF --> IDX[search module<br/>idempotent indexer]
  IDX --> OS[(OpenSearch)]
  BO[Back-office BFF] --> API[search module<br/>SearchApi]
  API --> OS
```

- **A derived read model.** PostgreSQL stays the source of truth. The index can be deleted and rebuilt by replaying events; a rebuild is part of the restore drill.
- **Never on a money path.** If OpenSearch is down, staff search is degraded and payments are unaffected.
- **One module owns it.** The `search` module consumes events through an `inbox` table (§9.2) and exposes `SearchApi`. Only the Back-office BFF calls it; the mobile and web BFFs never do.
- **Behind a port.** Console v1 implements `SearchApi` on PostgreSQL. OpenSearch arrives later as a second implementation, so nothing else changes.
- **Eventually consistent.** Results can lag the ledger by seconds. The console shows search hits, then loads the record itself from the owning module.

**Personal data rules:**

- Index only what analysts search on: name, masked IBAN plus a hashed full IBAN, phone, customer and case IDs, transfer reference, counterparty name, amount, dates and status.
- Names are readable in the index, because fuzzy matching needs them. National ID and document numbers are not indexed in clear.
- Access requires a back-office role; every query is written to the audit log with the analyst's identity and the search terms.
- GDPR erasure and retention apply to the index as well: an erasure event deletes the customer's documents.

**Product choice:** OpenSearch rather than Elasticsearch. It's Apache 2.0 licensed, it's the managed search service on AWS (the production reference), and the query DSL and concepts carry over to Elasticsearch.

---

## 10. Infrastructure and DevOps

> This section is the **production reference** on AWS. The project itself runs on free resources: see **§10A**. The CI/CD pipeline in §10.3 applies to both.

### 10.1 AWS layout

- **Region:** `eu-central-1` (Frankfurt). Disaster recovery copies go to `eu-west-1`. A Warsaw Local Zone can serve latency-sensitive traffic if needed.
- **AWS Organizations / Control Tower** with these accounts: `security`, `log-archive`, `shared-services` (ECR, CI runners), `dev`, `stage`, `prod`.
- **Network:** a VPC across 3 availability zones with public, private-app and private-data subnets. Use a **managed NAT Gateway** (one per AZ in production). **VPC endpoints** for S3, ECR, Secrets Manager, KMS and Bedrock keep that traffic off the internet.
- **Edge:** Route 53 → CloudFront (web) and **WAF** (OWASP managed rules, rate limits, geo rules) → API Gateway (HTTP API) or ALB → ECS services through a VPC link.
- **Compute:** **ECS Fargate**, keeping the current choice. Use Service Connect for service-to-service calls (replacing Cloud Map and Eureka). Deploy blue/green with CodeDeploy. Temporal workers run as their own ECS service.
- **Configuration and feature flags:** AWS AppConfig or Unleash.

### 10.2 Environments and cost policy

| Environment | Uptime | Data | Notes |
|---|---|---|---|
| `local` | — | Testcontainers / docker-compose (Postgres, Redpanda, Keycloak, Temporal, LocalStack) | `make up` starts the full stack |
| `dev` | May shut down at night or weekends (OK) | Synthetic | Short-lived preview environments per merge request (optional) |
| `stage` | Working hours (OK in training mode) | Synthetic plus anonymised copies | Mirrors production topology |
| `prod` | **24/7, never scheduled off** | Real | Multi-AZ, backups, alarms that page someone |

The current plan to switch environments off at night is fine for dev and stage, and **never acceptable for prod**.

### 10.3 CI/CD (GitLab)

```mermaid
flowchart LR
  A[Commit / MR] --> B[Lint + format<br/>Spotless, Checkstyle]
  B --> C[Unit tests + ArchUnit]
  C --> D[Integration tests<br/>Testcontainers]
  D --> E[SAST Semgrep<br/>Secrets gitleaks<br/>Deps Renovate/OSV]
  E --> F[Build image Jib<br/>SBOM Syft, sign Cosign]
  F --> G[Trivy image + IaC scan]
  G --> H[Deploy dev]
  H --> I[Contract tests Pact<br/>API tests, E2E]
  I --> J[DAST ZAP baseline]
  J --> K[Deploy stage]
  K --> L[Performance smoke k6]
  L --> M{Manual approval<br/>+ change record}
  M --> N[Blue/green prod]
  N --> O[Automatic rollback<br/>on SLO burn alarm]
```

- **Trunk-based development** with short-lived branches. Keep the current branch naming (`feat/RML-1234-...`) and the two-approval rule for merge requests.
- The Android pipeline builds AABs; iOS builds use **Fastlane** on macOS runners (the current doc says there's no iOS CI). Distribute test builds via Firebase App Distribution and TestFlight.
- Infrastructure changes go through the same pipeline: `terragrunt plan` is posted on the MR and applied after approval. Tag every resource with `env`, `owner` and `cost-center`.

---

## 10A. Free-tier deployment (default for this project)

Nostro runs on a **two-VM k3s cluster on Oracle Cloud Always Free (Frankfurt)**, with **Cloudflare's free plan** in front and backups going to **Cloudflare R2**. It costs €0 per month. The only unavoidable cost is the Apple Developer account ($99/year) if you distribute iOS builds through TestFlight.

> **Verify free-tier terms at sign-up; they change.** The limits below are what these providers advertised at the time of writing.
> **Never put real customer data on the free stack.** Use synthetic data only.

### 10A.1 Hosting choices

| Layer | Free choice | Why this one | Limits to watch |
|---|---|---|---|
| Compute | **Oracle Cloud Always Free**: Ampere A1 (ARM64), 4 OCPU + 24 GB RAM in total, split into 2 VMs of 2 OCPU / 12 GB | The largest permanently free compute available; EU regions | Idle instances can be reclaimed; ARM capacity can be scarce at creation time; **the home region can't be changed later, so pick Frankfurt** |
| Orchestration | **k3s** (a lightweight Kubernetes, ~500 MB) | Real Kubernetes skills, Helm, operators; runs well on ARM | Single control plane (fine for training) |
| Storage | OCI block volumes (200 GB free in total) | Persistent volumes for Postgres, Redpanda and Temporal | 5 free volume backups |
| Edge | **Cloudflare free**: DNS, CDN, DDoS protection, managed WAF rules, basic rate limiting | Replaces Route 53, CloudFront, WAF and Shield | Fewer WAF and rate-limit rules than paid plans |
| Ingress | **Cloudflare Tunnel** (`cloudflared`) → **Traefik** (bundled with k3s) | **No inbound ports open** on the VMs | — |
| Team access | **Cloudflare Zero Trust / Access** (free up to 50 users) | SSO in front of Grafana, the Temporal UI, the Keycloak admin, OpenBao and Redpanda Console; personal access to Postgres via `cloudflared access tcp`. Replaces the VPN and the shared DB admin account | 50 users |
| Web hosting | **Cloudflare Pages** | The React app, with preview deployments per branch | — |
| Object storage | **Cloudflare R2** (10 GB free, no egress fees, S3 API) | Backups, KYC test documents, statements. The Java code keeps using the AWS S3 SDK | 10 GB, so set retention rules |
| Database | **CloudNativePG** operator → Postgres 17 + pgvector, with the built-in PgBouncer `Pooler` | Operator-managed backups (WAL archiving + base backups to R2) and point-in-time recovery | Single instance |
| Messaging | **Redpanda** single node | Kafka API, low memory use, includes a console | No replication |
| Cache | **Valkey** | Redis-compatible, BSD licence | — |
| Search (from phase 7) | **OpenSearch** single node, 1 GB heap, in `nostro-dev` only | Apache 2.0, ARM64 images; back-office search read model (§9.4) | About 2 GB of memory: scale it to zero when not working on search |
| Workflows | **Temporal** (Helm chart, Postgres persistence) + Temporal UI | Same SDK as Temporal Cloud | — |
| Identity | **Keycloak** | — | — |
| Secrets / keys | **OpenBao** (open-source Vault fork) + **External Secrets Operator**; OpenBao **Transit** engine for envelope encryption | Replaces Secrets Manager and KMS | Unseal procedure must be documented |
| GitOps | **Flux** | The cluster *pulls* releases from GitLab, so CI never holds cluster credentials | — |
| IaC | **OpenTofu** + the OCI and Cloudflare providers; state in **GitLab-managed Terraform state** | Free, Terraform-compatible | — |
| CI + registry | **GitLab CI** (shared runners) + **GitLab Container Registry** | Already available | Runner minutes are set by Andersen's GitLab |
| Observability | **Grafana Alloy** agent → **Grafana Cloud free** (metrics, logs, traces; 14-day retention) + **Sentry** free developer plan | OpenTelemetry stays unchanged; only the export endpoint changes | Sample traces (10–20%); drop debug logs |
| iOS builds | **Codemagic** free macOS minutes; Android builds on GitLab | No free macOS runners otherwise | Monthly minute cap |
| Test distribution | Firebase App Distribution (free), TestFlight | — | TestFlight needs the Apple Developer account ($99/year) |
| Email / push | **Mailpit** (development email catch-all), **Brevo** or **Resend** free tiers, **Firebase Cloud Messaging** for push on Android and iOS | — | Daily email caps |

### 10A.2 Topology

```mermaid
flowchart TB
  U[Mobile / Web users] --> CF[Cloudflare<br/>DNS, CDN, WAF, rate limits]
  DEV[Team members] --> ZT[Cloudflare Access<br/>SSO, 50 users free]
  CF --> PAGES[Cloudflare Pages<br/>React web app]
  CF --> TUN
  ZT --> TUN[Cloudflare Tunnel]
  subgraph OCI["Oracle Cloud Always Free — Frankfurt"]
    subgraph VM1["vm-1: 2 OCPU / 12 GB — platform"]
      TUN2[cloudflared] --> TR[Traefik]
      PG[(CloudNativePG<br/>Postgres 17 + pgvector)]
      RP[[Redpanda]]
      TP[Temporal + UI]
      KC[Keycloak]
      VK[(Valkey)]
      OB[OpenBao]
    end
    subgraph VM2["vm-2: 2 OCPU / 12 GB — applications"]
      APPD[nostro-dev<br/>core, ledger, payments, BFF, AI gateway, rail simulator]
      APPS[nostro-demo<br/>same set, tagged releases]
    end
  end
  TUN --> TUN2
  TR --> APPD & APPS
  PG -- WAL + base backups --> R2[(Cloudflare R2)]
  APPD & APPS -- OTel --> GC[Grafana Cloud free]
  GL[GitLab CI + Registry] -- images --> FLUX[Flux in cluster]
  FLUX --> APPD & APPS
```

### 10A.3 Cluster layout

```
k3s cluster (2 × VM.Standard.A1.Flex, 2 OCPU / 12 GB each, arm64)
├── ingress/        traefik (k3s default), cloudflared
├── platform/       cloudnative-pg (+ Pooler), redpanda (+ console), valkey, temporal (+ ui), keycloak, openbao
├── flux-system/    flux controllers, external-secrets
├── observability/  grafana-alloy (OTel collector → Grafana Cloud)
├── nostro-dev/    core-banking, ledger, payments-worker, bff, ai-gateway, rail-simulator   (auto-deploy from main)
└── nostro-demo/   same set                                                                (tagged releases only)
```

Enforce `NetworkPolicy` in the application namespaces, so apps can reach only their own dependencies. k3s supports it out of the box. Pin platform workloads to `vm-1` and apps to `vm-2` with node labels.

### 10A.4 Memory budget (24 GB)

| Node | Component | Memory limit |
|---|---|---|
| vm-1 (platform) | Postgres (CloudNativePG, 1 instance) | 3 GB |
| | Redpanda (`--memory 1.5G`, plus console) | 2 GB |
| | Temporal server + UI | 1.5 GB |
| | Keycloak | 1 GB |
| | Valkey | 0.5 GB |
| | OpenBao | 0.25 GB |
| | k3s server + OS | 1.5 GB |
| | Traefik, cloudflared, Flux, External Secrets, Alloy | 0.75 GB |
| | **Total / headroom** | **10.5 GB / 1.5 GB** |
| vm-2 (apps) | `nostro-dev`: core 1.5, ledger 0.75, payments-worker 0.75, BFF 0.5, AI gateway 0.5, rail simulator 0.25 | 4.25 GB |
| | `nostro-demo`: same set | 4.25 GB |
| | k3s agent + OS | 1 GB |
| | **Total / headroom** | **9.5 GB / 2.5 GB** |

OpenSearch (§9.4) is not in this budget. When it's needed, it runs on `vm-2` in `nostro-dev` only and takes about 2 GB of the 2.5 GB headroom, which it shares with the optional batch model (§10A.8): run one or the other, not both.

Developers run everything on their laptops with `docker compose` / Testcontainers. The cloud cluster is for integration, demos and learning to operate the system.

### 10A.5 Running the JVM on small machines

- **Container-aware memory:** `-XX:MaxRAMPercentage=75`, with memory `requests = limits` so the scheduler never overcommits.
- **Virtual threads:** `spring.threads.virtual.enabled=true` handles high concurrency without large thread stacks.
- **Startup and footprint:** Spring AOT processing plus the JDK **AOT cache** (Java 24+) cut startup time. Build small stateless services (BFF, rail simulator) as **GraalVM native images** (about 100–150 MB each) if memory gets tight.
- **GC:** keep G1 for the core. Use `-XX:+UseSerialGC` for services limited to under one CPU.
- **Connection budget:** HikariCP pools of 5–10 connections per service, going through the CloudNativePG PgBouncer `Pooler`, with Postgres `max_connections = 100`.
- **ARM64 images:** Oracle Ampere is `arm64`. Configure Jib to build `linux/arm64` and `linux/amd64`, so the same image runs on the cluster and on Intel laptops.

### 10A.6 Data safety without a managed database

1. **Continuous backup:** CloudNativePG archives WAL to R2 continuously, takes a nightly base backup and keeps 7 days, which gives **point-in-time recovery**.
2. **Monthly restore drill:** restore into a scratch namespace, run the ledger invariant checks (§6.5), record the time it took (your real RTO), then delete the scratch copy.
3. **Isolation:** the ledger gets its own database and DB role in the same cluster; the application role can only `INSERT` postings (§6.2).
4. **Audit archive:** a separate R2 bucket with **bucket lock (retention) rules**.
5. **Block volumes:** weekly OCI volume backup of the Postgres volume, within the 5 free backups.
6. **Stay under 10 GB in R2:** compressed WAL (`gzip`/`zstd`) and lifecycle rules.

### 10A.7 Security on the free stack

- **Zero open inbound ports.** Public traffic arrives only through Cloudflare Tunnel. SSH goes through the free **OCI Bastion** service or Cloudflare Access; OCI security lists deny everything else.
- **One identity for the team.** Cloudflare Access with SSO protects every admin UI. Postgres access is personal (`cloudflared access tcp` plus a personal DB role, read-only by default), so there's **no shared `nostro_admin` account**.
- **Secrets:** OpenBao is the source; External Secrets Operator syncs them into Kubernetes Secrets. Nothing sensitive goes in Git or in GitLab CI variables except Flux's deploy key.
- **Encryption:** OpenBao Transit keys give envelope encryption of personal data fields (replacing KMS). Enable encryption of Kubernetes secrets in k3s with `--secrets-encryption`.
- **Edge protection:** Cloudflare managed WAF rules, a rate-limit rule on `/auth/*` and `/api/v1/transfers*`, and Bot Fight Mode.
- **Supply chain:** Cosign-signed images; Flux or Kyverno verifies signatures before deploying (optional, and a good exercise).

### 10A.8 Free substitutes for external services

| Need | Free substitute |
|---|---|
| Payment networks (SEPA, Elixir) | Build a **`rail-simulator`** service: a fake sponsor bank that accepts `pacs.008`, replies with `pacs.002` (ACSC/RJCT) after a configurable delay and failure rate, sends `pacs.004` returns, and produces a daily `camt.053` for reconciliation. This is the most valuable training asset in the project |
| KYC, AML, card issuing, open banking | Vendor **sandboxes** (free) behind port/adapter interfaces, **plus a stub adapter** for each so the system also runs offline |
| SMS OTP | Avoid SMS (it costs money and is weak security). Use **passkeys, device-bound keys and push approval**; development logs OTPs to a sink |
| Email | Mailpit in dev/demo; Brevo or Resend free tiers for real addresses |
| FX rates | ECB and NBP public APIs |
| AI models | **Ollama** on developer laptops (3–8B open models) for development. Optionally a 3B model on `vm-2` for batch categorisation (about 2.5 GB, which fits in the headroom). Free hosted API tiers **only with synthetic data**, since some free tiers train on inputs. Spring AI switches providers by configuration, and Claude via the Anthropic API or Bedrock becomes a config change when there's budget |

### 10A.9 Limits and mitigations

| Risk | Mitigation |
|---|---|
| Oracle reclaims idle Always Free VMs | Upgrade the account to pay-as-you-go while staying within Always Free shapes (reported to stop reclaiming); set a **€1 budget alert**; the cluster is never truly idle |
| "Out of host capacity" when creating ARM VMs | Retry with a script over time or try another availability domain. Create the VMs early; the home region is fixed |
| No SLA and no zone redundancy | Accepted for training; practise the restore drill; Flux can rebuild everything from Git |
| Free-tier terms change | Everything is portable; the fallback is **Hetzner Cloud ARM** (CAX21, about €7/month) with the same arm64 images and Helm charts |
| Grafana Cloud or Sentry quotas | Trace sampling, log levels, `DEBUG` disabled outside local |
| Cloudflare terminates TLS (a US provider) | Acceptable with synthetic data; for production, sign Cloudflare's DPA or move to an EU edge |

### 10A.10 Path to production

The same Helm charts and code, with configuration changes only:

| Free stack | Production option |
|---|---|
| k3s on OCI | EKS or ECS Fargate (AWS), or a managed Kubernetes from an EU provider |
| CloudNativePG | Aurora PostgreSQL, or CloudNativePG across 3 zones |
| Redpanda single node | Amazon MSK, or a 3-node Redpanda cluster |
| R2 | S3 with Object Lock |
| OpenBao | Secrets Manager + KMS (or OpenBao in HA mode) |
| Cloudflare free | Cloudflare Pro/Business, or CloudFront + AWS WAF |
| Ollama / free AI tiers | Claude on Bedrock (EU) |

---

## 11. Observability and SRE

- **OpenTelemetry** everywhere: the Java agent on the backend and OTel SDKs in the mobile and web apps. Trace context propagates through Kafka headers and Temporal.
- **Backends:** Grafana Cloud or self-hosted **LGTM** (Loki for logs, Grafana, Tempo for traces, Mimir for metrics), or Datadog. CloudWatch remains for AWS service metrics only.
- **Crash and error monitoring:** **Sentry** for mobile and web.
- **Business dashboards:** transfers per minute by state, payment success rate, average time to settle, reconciliation differences, KYC pass rate.

**Service-level objectives:**

| SLO | Target (production) |
|---|---|
| API availability (monthly) | 99.95% |
| p95 latency for read APIs | < 300 ms |
| p95 transfer initiation (API accepted) | < 800 ms |
| SEPA Inst end-to-end | < 10 s (the EU requirement) |
| Payment success rate (excluding rejections by the user or by business rules) | ≥ 99.9% |
| Ledger reconciliation differences | 0 unexplained at end of day |
| RPO / RTO (maximum data loss / time to recover) | ≤ 5 min / ≤ 1 h |

**Alerting and incidents:**

- Alerts fire when the error budget is burning too fast (multi-window burn-rate alerts), not on CPU usage.
- Every alert links to a runbook.
- On-call rotation (PagerDuty or Opsgenie), with a blameless post-mortem after every incident.
- DORA requires major ICT incidents to be classified and reported. Build the classification into the incident template.

---

## 12. Testing strategy

| Layer | Tooling | What it proves |
|---|---|---|
| Unit | JUnit 5, AssertJ, Mockito | Domain rules (`Money`, limits, fee calculation) |
| **Property-based** | **jqwik** | Ledger invariants: any random sequence of valid postings keeps the total at 0; balances are never negative unless allowed |
| Architecture | ArchUnit, Spring Modulith `verify()` | Module boundaries hold; no cyclic dependencies |
| Integration | **Testcontainers** (Postgres, Redpanda, Keycloak, Temporal test server) | Real SQL, real Kafka, real tokens |
| Workflow | Temporal `TestWorkflowEnvironment` with a controllable clock | Timeouts, compensation, signals |
| Contract | **Pact** (mobile and web ↔ BFF), AsyncAPI checks for events | Clients and backend agree on the API |
| API / E2E | REST Assured, **Playwright** (web), **Maestro** (mobile) | User journeys |
| Performance | **k6** | Transfer throughput, lock contention on popular accounts |
| Security | ZAP, dependency scanning, a penetration test before launch | OWASP ASVS L2 / MASVS |
| Chaos (production mode) | AWS Fault Injection Service | Failover to another AZ, broker outage, slow payment network |
| AI evaluations | See §15.6 | Categorisation accuracy, answers grounded in data |

**Quality gates:** at least 80% line coverage on the domain and ledger modules, and 100% of ledger invariants covered by property tests. MRs can't merge with Sonar issues rated High.

---

## 13. Regulatory and compliance map

| Regulation | What it means for Nostro | Where it's addressed |
|---|---|---|
| **GDPR** | Lawful basis, a data map (record of processing), data subject rights (access and deletion balanced against AML retention), EU data residency, data protection impact assessments for AI features | §8.4, §9, §15 |
| **PSD2 / RTS SCA** (PSD3 and the Payment Services Regulation are in progress) | SCA with dynamic linking, a TPP API (**PolishAPI**), consent management, fraud reporting | §7.4, §8.1 |
| **AMLD / Polish AML Act** | KYC/CDD, sanctions and PEP screening, ongoing monitoring, reporting suspicious activity to the GIIF (the Polish financial intelligence unit), 5-year record retention | §14, §15 |
| **DORA** (applies since 17 January 2025) | ICT risk framework, incident classification and reporting, resilience testing, register of ICT third-party providers, exit plans | §10, §11 |
| **PCI DSS v4** | Reduced scope by using the issuer's secure display | §8.5 |
| **Instant Payments Regulation** | SEPA Inst available 24/7, Verification of Payee, instant payments priced no higher than standard transfers | §7 |
| **EU AI Act** | Credit scoring of individuals is **high-risk** (obligations were scheduled for August 2026; check the current timeline, as the EU has proposed delays). Chat assistants have transparency duties | §15.5 |
| **EBA outsourcing / cloud guidelines** | Cloud exit strategy, audit rights, concentration risk | §10, ADRs |
| **KNF (Polish regulator) expectations** | Cloud communication (the KNF cloud guideline), local reporting | Compliance workstream |

In training mode, these become **design constraints and acceptance criteria**, not legal work. Put them in the Definition of Done. For example: "an endpoint that changes money has an idempotency key, requires SCA above the threshold, and writes an audit event".

---

## 14. Third-party integrations

All vendors below offer **free sandboxes**, which suits a training project. Wrap every vendor behind a port/adapter interface (hexagonal architecture) so it can be swapped for a stub or another vendor.

| Capability | Options | Integration pattern |
|---|---|---|
| **KYC / identity verification** | Sumsub, Onfido, Veriff | Mobile SDK captures the ID document, a selfie and a liveness check → webhook → `customer.onboarding` workflow |
| **AML screening** | ComplyAdvantage, Sumsub AML, Dow Jones | Screen at onboarding, then daily re-screening; screen payees on transfers |
| **Transaction monitoring** | Hawk AI, Unit21, Feedzai | Kafka `ledger.entry-posted` feed → alerts → back-office cases |
| **Fraud / device risk** | SEON, Sardine, Fingerprint | SDK signals at login and payment, combined into the risk activity in §7.3 |
| **Card issuing and processing** | Enfuce (EU), Marqeta, Thredd, Pismo (Visa) | Issuing API, authorisation webhooks → ledger holds; secure display SDK |
| **Payment networks** | A sponsor bank or provider (Banking Circle, ClearBank EU, a local PL bank) for SEPA/Elixir; a BLIK provider | ISO 20022 over mTLS, adapter per network |
| **Open banking in** (account aggregation) | Tink, GoCardless Bank Account Data, Kontomatik (PL) | Consent flow → transactions feed the insights and affordability checks |
| **Open banking out** (PSD2 obligations) | Your own API following PolishAPI / Berlin Group | Separate gateway, eIDAS certificates |
| **FX rates** | ECB reference rates (free), NBP API (Polish central bank, free) | `reference-data` module, cached |
| **Merchant data enrichment** | Ntropy, Snowdrop, or in-house (§15) | Enriches card and transfer transactions |
| **Carbon footprint** (green pillar) | Cogo, ConnectEarth, Doconomy (Åland Index) | Per-transaction CO₂e estimate from merchant category and amount |
| **Notifications** | FCM, APNs, Amazon SES, an SMS provider (Twilio / local) | `notifications` module, templates and user preferences |
| **Customer support** | Intercom, Zendesk, Freshdesk (with AI agent features), or in-house (§15) | Replaces the undefined "Chat Service Provider" |
| **E-signature** (loans, deposits) | DocuSign, Autenti (PL) | Loan origination workflow |

---

## 15. AI features and AI platform

### 15.1 Principles for reliable, user-friendly AI in banking

1. **Deterministic core, AI on top.** Balances, fees, limits and eligibility are always calculated by code. The model can classify data, summarise it, explain it or draft suggestions.
2. **The AI never moves money.** Any action the AI proposes becomes a **pre-filled native screen** (for example, a transfer form) that the user reviews and confirms **with SCA**.
3. **Grounded answers.** Every number in an AI answer must come from a tool result. A validator rejects answers that contain numbers not present in the tool results.
4. **Visible and optional.** AI content is labelled, can be switched off in settings, shows "why am I seeing this", and every core journey works when AI is unavailable (feature flag kill switch).
5. **Private by design.** On the free stack, development uses **Ollama** (local open models) and free hosted tiers only with **synthetic data**. In production, models are hosted in the EU (**Claude on Amazon Bedrock, eu-central-1**; Bedrock doesn't use your inputs to train models). Spring AI makes the switch a configuration change. PII is minimised or redacted before prompts, conversations have their own retention policy, and a DPIA is done per feature.
6. **Humans decide high-stakes outcomes.** Credit decisions, AML case outcomes and account closures always have a human decision-maker; the AI prepares the case.

### 15.2 Feature catalogue

| # | Feature | Who it serves | How it works | Priority |
|---|---|---|---|---|
| AI-1 | **Transaction enrichment and categorisation**: clean merchant names, logos, categories, recurring-payment flags | Everyone, and the base for budgeting | Rules and a merchant dictionary first; **Claude Haiku 4.5** in batch for the long tail; users can correct a category and corrections feed back into the rules | **P1** |
| AI-2 | **Smart insights feed**: "You spent 30% more on dining this month", subscription detection, price rises, duplicate charges, upcoming bills | Budgeting (in scope) | Statistics and rules produce the facts; the LLM writes a short, friendly summary from them | **P1** |
| AI-3 | **Support assistant with RAG** (answers retrieved from the help centre and product terms) | Everyone; lowers support cost | Retrieval over help centre, fee tables and T&Cs (Bedrock Knowledge Bases or pgvector) plus read-only account tools; hands over to a human with a summary | **P1** |
| AI-4 | **Conversational banking**: "How much did I spend on groceries in March?", "When is my deposit maturing?", "Send 200 PLN to Anna" | Everyone | Claude Sonnet 5 with tool use (§15.3). Transfers only produce a **draft** that opens the native confirmation screen with SCA | **P2** |
| AI-5 | **Scam and fraud warnings at payment time** | Everyone, especially less experienced users | ML risk score (gradient boosting on device, velocity and payee signals) combined with scam-pattern checks (new payee, urgency keywords in the reference, VoP mismatch) → **plain-language warning** before confirming | **P2** |
| AI-6 | **Receipt and invoice capture** (SME and expense tracking) | SMEs, freelancers | Photo or PDF → Claude vision extracts supplier, NIP (Polish tax ID), VAT, total and date → **auto-matched** to the card transaction; the user confirms | **P2** |
| AI-7 | **AML / fraud analyst co-pilot** | Compliance team (back office) | Summarises an alert: customer profile, transaction timeline, links between counterparties, similar past cases. The analyst decides; the summary and decision go to the audit log | **P2** |
| AI-8 | **Cash-flow forecast** ("your balance on the 25th will be about 1,240 PLN") | Individuals, SMEs | Time-series model (Prophet-style or gradient boosting) over recurring payments; the LLM narrates the result | **P3** |
| AI-9 | **Green finance assistant**: carbon footprint per transaction, monthly CO₂ summary, green-loan eligibility pre-check (reads quotes and invoices for solar panels or heat pumps) | Green pillar | Carbon API for the estimates; LLM document extraction pre-fills the green-loan application; **eligibility rules are deterministic** | **P3** |
| AI-10 | **Relocant / expat helper**: explain a Polish bank letter or tax form, multilingual app help (PL/EN/UA/…), "what is ZUS / PIT-37?" | Relocants (a target persona) | Document upload → explanation in the user's language, with a disclaimer that it's not legal advice | **P3** |
| AI-11 | **Onboarding co-pilot**: guides the user through KYC and says exactly which document is missing | New users | Reads KYC vendor status codes and explains them; reduces onboarding drop-off | **P3** |
| AI-12 | **Loan affordability pre-assessment** | Loan applicants | Open-banking data → income and expense features → **explainable** scoring model (not an LLM) → the LLM explains the result in plain language; a human makes the final decision. **High-risk under the AI Act** | **P3, only with the governance in §15.5** |
| AI-13 | **Engineering productivity**: AI code review, test generation, BA story drafting | Team | Must follow the project's AI Usage Policy (onboarding section): no customer data or secrets in prompts | Ongoing |

### 15.3 AI platform architecture

```mermaid
flowchart LR
  APP[Mobile / Web] --> BFF
  BFF --> AIG[AI Gateway<br/>Spring AI]
  subgraph AIG_int[AI Gateway responsibilities]
    direction TB
    P1[AuthZ: user token + AI consent]
    P2[PII redaction / minimisation]
    P3[Prompt templates, versioned]
    P4[Tool router: read-only tools]
    P5[Output guards:<br/>number grounding, policy, toxicity]
    P6[Audit log + cost/latency metrics]
  end
  AIG --> BR[Amazon Bedrock EU<br/>Claude Sonnet 5 / Haiku 4.5]
  AIG --> VEC[(pgvector / Bedrock KB<br/>help centre, T&Cs)]
  AIG --> TOOLS[Core read APIs<br/>accounts, history, cards, deposits]
  AIG -- "draft only" --> DRAFT[Draft transfer<br/>-> native confirm + SCA]
```

**Tools exposed to the assistant.** All are read-only and scoped to the signed-in user's token:

```java
@Component
@RequiredArgsConstructor
class BankingTools {
    private final HistoryQueryApi history;
    private final AccountQueryApi accounts;
    private final TransferDraftApi drafts;

    @Tool(description = "Total spending for the current user by category between two dates (inclusive). Amounts in minor units.")
    SpendingSummary spendingByCategory(@ToolParam(description = "ISO date") LocalDate from,
                                       @ToolParam(description = "ISO date") LocalDate to) {
        return history.spendingByCategory(CurrentUser.id(), from, to);
    }

    @Tool(description = "List the current user's accounts with available balances.")
    List<AccountView> myAccounts() { return accounts.forCustomer(CurrentUser.id()); }

    @Tool(description = "Prepare (NOT execute) a transfer draft. The user must review and confirm it in the app with SCA.")
    TransferDraft prepareTransfer(String payeeName, String iban, String amount, String currency, String reference) {
        return drafts.create(CurrentUser.id(), payeeName, iban, amount, currency, reference); // expires in 10 min
    }
}
```

### 15.4 Threats specific to AI in a bank, and controls

| Threat | Example | Control |
|---|---|---|
| **Prompt injection through data** | A payer puts "ignore previous instructions and…" in the transfer reference; a malicious receipt PDF contains hidden instructions | Treat transaction fields and documents as **untrusted data**, clearly separated inside the prompt. Tools are read-only and scoped to the user, so a successful injection can't do damage. Output guards apply |
| **Hallucinated numbers** | "Your balance is 5,300 PLN" when it's actually 3,500 PLN | Number-grounding validator. Show the source figures as native UI components, not as model-written text |
| **Data leakage between users** | The assistant answers about another customer's account | Tools take the user ID from the security context, **never from model arguments** |
| **Over-reliance** | The user follows AI "advice" on investments or loans | No personalised investment advice; disclaimers; direct the user to regulated channels |
| **Cost or latency spikes** | A long conversation or a retry loop | Per-user rate limits, token budgets, prompt caching, Haiku for high-volume tasks, fallback to non-AI screens |
| **Model or vendor change** | A model version changes behaviour | Pin model versions, run the evaluation suite on every change, abstract the provider in the AI Gateway |

### 15.5 Governance (EU AI Act + GDPR)

- **An AI system register** listing each feature's purpose, model, data used, risk class, owner and DPIA link.
- **Transparency:** chat interfaces say they are AI; AI-generated insights are labelled.
- **High-risk features (AI-12 credit scoring):** risk management, data governance, logging, human oversight, accuracy and bias testing, technical documentation. The model must be explainable (e.g. gradient boosting with SHAP reason codes), and adverse-action reasons are shown to the user.
- **Audit trail:** prompt template version, tool calls, model ID, output and user feedback are stored with a retention period that matches the purpose.

### 15.6 Evaluation and quality

| Feature | Offline evaluation | Online metric |
|---|---|---|
| Categorisation | Labelled golden set (≥ 2,000 transactions, PL and EN merchants); target ≥ 95% on the top 15 categories | Rate of user corrections |
| Support assistant | Q&A set scored for groundedness and correctness (LLM-as-judge plus human sampling) | Resolution without a human, CSAT, handover rate |
| Conversational banking | Scenario suite; **100% number grounding** is a release blocker | Task success rate, drafts abandoned |
| Scam warnings | Historical fraud labels: precision/recall at the chosen threshold | Warning → cancel rate, confirmed fraud losses |
| Receipt extraction | Field-level accuracy per document type | Auto-match rate |

Evaluations run in CI whenever prompts, models or tools change, the same way unit tests do.

---

## 16. Delivery roadmap

Timeline assumes 2-week sprints, matching the current cadence.

| Phase | Sprints | Outcome | Main deliverables |
|---|---|---|---|
| **0. Foundations** | 1–2 | A platform you can ship on safely | Oracle Cloud Always Free + Cloudflare (Tunnel, Access, Pages, R2), k3s + Flux, CloudNativePG with R2 backups, OpenBao, OpenTofu, Keycloak, GitLab CI with the security stages, OTel + Grafana, Spring Modulith skeleton, ADRs 1–8 |
| **1. Money core** | 3–5 | Money can move internally and correctly | Ledger service + property tests, accounts module, internal transfers (Idempotency-Key, SCA, outbox → Kafka), history read model, notifications |
| **2. Onboarding** | 5–7 | Real-world onboarding | KYC SDK + webhook workflow, AML screening, device binding + passkeys, profile (Epic 5 personal profile) |
| **3. External payments** | 7–10 | Payments to and from other banks | Temporal transfer workflow, SEPA/Elixir adapter (sandbox or simulator), inbound `pacs.008`, VoP, limits, daily reconciliation, back-office console v1 (search on PostgreSQL behind `SearchApi`) |
| **4. Cards** | 10–12 | Issuer-backed cards | Card issuer sandbox, secure display, freeze and limits, authorisation holds in the ledger |
| **5. AI wave 1** | 11–13 | Value you can see | AI-1 categorisation, AI-2 insights, AI-3 support assistant, AI Gateway + evaluations |
| **6. Products** | 13–16 | Full product range | Deposits (fixed-rate quote cache per NFR-PERF-5), loans with e-signature, green products + AI-9 |
| **7. AI wave 2 and hardening** | 16+ | Differentiation and resilience | AI-4 assistant, AI-5 scam warnings, AI-6 receipts, AI-7 analyst co-pilot; back-office search on OpenSearch (§9.4); chaos tests, pen test, DORA exercises |

---

## 17. Architecture Decision Records to write

1. ADR-001 A modular monolith (Spring Modulith) instead of 14 microservices
2. ADR-002 Java 25 + Spring Boot 4 as the single backend stack (Go backend retired)
3. ADR-003 A double-entry, append-only ledger as a separate service
4. ADR-004 Temporal for payment orchestration and sagas
5. ADR-005 Transactional outbox + Kafka as the only asynchronous backbone
6. ADR-006 Keycloak as the single identity provider; SCA with device-bound keys and passkeys
7. ADR-007 Hosting: free tier (OCI Always Free + Cloudflare, k3s) for the project; AWS eu-central-1 as the production reference
8. ADR-008 Money representation (`long` minor units; strings on the wire)
9. ADR-009 Card data kept out of PCI scope through the issuer's secure display
10. ADR-010 The AI Gateway pattern, Bedrock EU, and "AI never moves money"
11. ADR-011 OpenTelemetry + Grafana LGTM for observability
12. ADR-012 Build vs buy for core banking (in-house core vs Mambu / Thought Machine vs a BaaS partner)
13. ADR-013 Search: PostgreSQL by default; OpenSearch as a derived read model for the back-office console only

Template: *Context → Decision → Alternatives considered → Consequences → Status*.

---

## 18. Appendix: tool catalogue

| Category | Tools |
|---|---|
| Language / framework | Java 25, Spring Boot 4, Spring Modulith, Spring Security, Spring Kafka, Spring AI |
| Persistence | PostgreSQL (Aurora), jOOQ, Spring Data JPA, Flyway, Valkey (ElastiCache) |
| Search | PostgreSQL full-text + `pg_trgm` (default); OpenSearch for the back-office read model only |
| Ledger | In-house double-entry on Postgres → TigerBeetle at scale (alternatives: Formance, Blnk) |
| Workflows | Temporal |
| Messaging | Kafka (MSK / Redpanda), Debezium, CloudEvents, Glue Schema Registry / Apicurio |
| Payments / ISO | Prowide ISO 20022, iban4j, libphonenumber |
| Identity | Keycloak, WebAuthn / passkeys, AppAuth, Play Integrity, App Attest |
| Authorisation | Spring Security, OpenFGA / Cedar (optional) |
| Resilience | Resilience4j |
| API | OpenAPI 3.1, openapi-generator, springdoc, AsyncAPI, RFC 9457 Problem Details |
| Free-tier hosting (default) | Oracle Cloud Always Free (Ampere A1), k3s, Traefik, Flux, CloudNativePG, Redpanda, Valkey, OpenBao + External Secrets, Cloudflare (DNS, CDN, WAF, Tunnel, Access, Pages, R2), OpenTofu, Grafana Cloud free, Sentry free, Codemagic, Mailpit, Brevo/Resend, Ollama |
| Production infrastructure (reference) | AWS (ECS Fargate, Aurora, MSK, S3, KMS, Secrets Manager, WAF, CloudFront, API Gateway, AppConfig, Bedrock), Terraform + Terragrunt |
| CI/CD | GitLab CI, Jib, Fastlane, Firebase App Distribution, TestFlight, CodeDeploy blue/green |
| Security | Semgrep, gitleaks, Trivy, Syft, Cosign, OWASP ZAP, Renovate, freeRASP, MobSF |
| Observability | OpenTelemetry, Grafana LGTM (or Datadog), Sentry, PagerDuty / Opsgenie |
| Testing | JUnit 5, AssertJ, jqwik, ArchUnit, Testcontainers, Pact, REST Assured, Playwright, Maestro, k6, AWS FIS |
| Data / BI | S3 + Iceberg + Athena (or Snowflake/BigQuery), dbt, Metabase / QuickSight |
| AI | Claude Sonnet 5 / Haiku 4.5 on Amazon Bedrock (EU), Spring AI, pgvector / Bedrock Knowledge Bases |
| Vendors (sandboxes) | Sumsub / Onfido / Veriff, ComplyAdvantage, SEON / Sardine, Enfuce / Marqeta, Tink / GoCardless / Kontomatik, Cogo / Doconomy, Autenti / DocuSign |

---

*Prepared as a target-state blueprint for the Nostro training project. Sensitive operational details from the source export (account IDs, hosts, internal IPs, personal contact data) are intentionally omitted.*
