# VoP Service — Functional Requirements (FRD)

|              |                                                                                   |
| ------------ | --------------------------------------------------------------------------------- |
| **Service**  | `vop-service` (VoP = Verification of Payee)                                        |
| **Builder**  | the Node.js developer (planned)                                                    |
| **Version**  | 0.3, 2026-12-19 (history in §19)                                                  |
| **Status**   | Draft. A proposal: the decisions in §17 are still open.                           |
| **Based on** | `docs/discussions/2026-12-19-real-needs-nodejs-services.md`, blueprint §7.4, the EU Instant Payments Regulation, the EPC VoP scheme |

## VoP in one minute

> [!abstract] The whole idea
> **The problem.** Banks send money by account number. For years, nobody checked the name the customer typed. A fake account number in a fake email was enough to steal money.
>
> **The fix.** Before the customer pays, Nostro asks the payee's bank: *"Does this IBAN belong to this name?"* The customer sees one of four answers and decides.
>
> **The service.** `vop-service` asks other banks for Nostro's customers, and answers other banks about Nostro's customers. It never moves money.
>
> **Why now.** It is EU law: in the euro area since 9 October 2025, in Poland by 9 July 2027.

```
You ──"pay Jan Nowak"──▶ Nostro ──"is this IBAN Jan Nowak's?"──▶ Jan's bank
                                ◀── MATCH · CLOSE MATCH · NO MATCH · NOT POSSIBLE
```

## The golden rules

1. **`vop-service` never moves money.** It only answers a question.
2. **The bank warns; the customer decides.** No answer blocks a payment.
3. **A timeout is not a "no".** Silence gives NOT POSSIBLE, never NO MATCH.
4. **Names are private.** No name with NO MATCH. No names in logs or events.
5. **Answer from our own copy.** `account-service` and `customer-service` stay the truth.
6. **One set of name rules for both directions.**

## How to read

| Part | What | When |
|---|---|---|
| **A** (§1–§8) | Understand VoP | First. About 10 minutes |
| **B** (§9) | The architecture, in pictures | Second |
| **C** (§10–§15) | What to build | When you plan tickets |
| **D** (§16–§19) | The plan and the handover | When you hand the service over |

---

# Part A · Understand

## 1. The problem

You pay your landlord, Jan Nowak, 800 EUR rent every month. An email "from Jan" says: *"New bank. Send the rent to this account."* The email is fake. You pay.

```
you type                        what the bank does
Name:    Jan Nowak         →    nothing: the name is not checked
Account: PL83 1140 … 7716  →    sends 800 EUR there (Piotr's account, the fraudster)
```

Your 800 EUR is gone. With VoP, your bank first asks Jan's bank: "is this account Jan Nowak's?" The answer is "no". You see a red warning and keep your money.

- **Payer:** the one who pays (you). **Payee:** the one who gets paid (Jan).
- **VoP:** checking the payee.
- **It is real:** the Netherlands has checked names this way since 2017, the UK since 2020. Now the whole EU must.

## 2. The account number: IBAN

```
PL  61  1090 1014  0000 0712 1981 2874
│   │       │               └─ account number: which account in that bank
│   │       └─ bank code: which bank
│   └─ check digits: catch typing mistakes
└─ country
```

- **The check digits catch a typo.** They cannot catch a valid number that belongs to the wrong person. That is VoP's job.
- **The bank code** tells `vop-service` which bank to ask. For Nostro's own IBANs, it also tells which cell holds the account (§9.1).

## 3. The four answers

| Answer | When | The customer sees |
|---|---|---|
| 🟢 MATCH | The name fits | Nothing special. Go on |
| 🟡 CLOSE MATCH | Almost: "Jan Nowk" for Jan Nowak | "Did you mean **Jan Nowak**?" |
| 🔴 NO MATCH | Another person's account | A red warning. **No name** is shown |
| ⚪ NOT POSSIBLE | No answer within 5 seconds, or the bank is not in the scheme | "We could not check the name" |

The customer may pay after any answer. In the euro area's first days, one large provider saw 61% MATCH, 25% CLOSE MATCH and 14% NO MATCH. Matching names well matters.

## 4. Two directions

```
we ask:    You ──pay──▶ Nostro ──question──▶ Jan's bank
they ask:  Tomasz ──pay──▶ Tomasz's bank ──question──▶ Nostro   (about Anna, our customer)
```

Every bank must do both. "They ask" is traffic from outside, at any hour, and Nostro does not decide how much of it arrives.

## 5. How Nostro reaches another bank

```
vop-service ──▶ RVM ──▶ Jan's bank
                 ▲
        EPC Directory Service: the list of banks and their addresses
```

| Part | What it is |
|---|---|
| **RVM** | A company that carries VoP questions between banks. One connection instead of thousands. In Poland, KIR can do it |
| **EPC Directory Service** | The official list of banks in the scheme, with the address where each one answers. Run by SWIFT |
| **The VoP scheme** | The rulebook of the EPC (European Payments Council): four answers, **5 seconds at most, 1 second as the target** |
| **`rail-simulator`** | Nostro's test app. It plays the RVM and all other banks, including slow and silent ones |

## 6. The law

| What | When |
|---|---|
| Euro area | Since **9 October 2025** |
| Poland, payments in euros | By **9 July 2027** |
| Poland, payments in złoty | A Polish version, expected around 2028 |
| All credit transfers in the EU | The PSR (agreed November 2025, being finalised) |

The check is free for the customer. And the law says who pays when it goes wrong:

```
the bank did not check, the money went wrong   → the bank pays it back
the bank warned NO MATCH, the customer paid    → the customer carries the risk
```

So Nostro must **prove** what it checked and answered (the check log), and `payment-service` keeps what the customer chose.

## 7. Names are tricky

| Typed | Account holder | Answer | Why |
|---|---|---|---|
| Jan Nowak | Jan Nowak | MATCH | the same |
| jan  nowak | Jan Nowak | MATCH | case and spaces do not count |
| Nowak Jan | Jan Nowak | MATCH | word order does not count (our rule) |
| Lukasz Zak | Łukasz Żak | MATCH | Polish letters |
| Mueller | Müller | MATCH | German letters |
| Jan Nowk | Jan Nowak | CLOSE MATCH | a small typo |
| J. Nowak | Jan Nowak | CLOSE MATCH | an initial |
| Nostro | Nostro sp. z o.o. | CLOSE MATCH | a company's legal form |
| Piotr Zieliński | Jan Nowak | NO MATCH | another person |

- **How:** clean both names the same way (*normalise*), then measure how alike they are, from 0 to 1 (*score*). Two lines in the market profile decide which answer it is.
- **Joint account:** a match with either owner counts. Only that owner's name is shown.
- **Name harvesting:** someone sends thousands of IBANs to learn whose they are. Limits per caller stop it.

## 8. What vop-service owns

| `vop-service` owns | It does not own |
|---|---|
| Asking other banks (we ask) | Money → `ledger-service` |
| Answering other banks (they ask) | The truth about accounts and names → `account-service`, `customer-service` |
| The name rules (one Matcher) | The payment and the customer's choice → `payment-service` |
| Its copy of IBAN → names | Logging in and SCA → Keycloak |
| The check log, its proof | Fraud decisions → `compliance-service` |
| Limits and privacy | |

> [!question] 🧠 Check yourself
> 1. Before VoP, what did the bank use to send money: the name or the number?
> 2. One wrong digit in an IBAN: is that a job for VoP?
> 3. Jan's bank stays silent for 5 seconds. Which answer?
> 4. Anna banks with Nostro. Tomasz pays her from another bank. Who answers the check?

> [!success]- Answers
> 1. The number. 2. No: the check digits catch it. 3. NOT POSSIBLE. 4. Nostro: `vop-service`, from its own copy of names.

---

# Part B · Architecture

## 9. The architecture

### 9.1 Words in the pictures

| Word | What it is | In Nostro |
|---|---|---|
| **RVM** | A company that carries VoP questions between banks. Nostro connects once, not to thousands of banks | KIR in Poland; the `rail-simulator` in tests |
| **Certificate** | A signed file that proves which company runs a server. The lock icon in your browser is one | Every bank that calls Nostro shows one |
| **mTLS** | Both sides show a certificate, so each knows who is calling | Between the RVM and the edge |
| **Edge** | The only server of a cell the internet can reach. It checks the certificate and refuses everyone else | Nginx, decided 2026-10-17 (Traefik on k3s later) |
| **Cell** | One full copy of Nostro per country: its own services and databases, holding that country's data only | Cell PL, cell DE (decided 2026-12-13). Cells ask each other like separate banks |
| **Event** | A short message that says something happened | "account opened" |
| **Kafka** | Where events are posted. Any service can read them, now or later | `account-service` posts, `vop-service` reads |
| **Outbox** | The event is saved in the same transaction as the change, then sent. A crash cannot lose it | Every service that sends events |
| **Holder directory** | `vop-service`'s own copy of IBAN → names. The owners stay the truth | Answers in 1 second without calling anyone |
| **Check log** | Every name check: what was asked, what was answered. Never changed | The proof the law needs |
| **Audit trail** | Every change or look-up made by a person. Never changed | FR-13: "Ramin changed the MATCH line" |
| **App log** | Technical messages for developers. Never names | "vop-service started" |

```
Tomasz's bank ──▶ RVM ──▶ Edge (Nginx) ──▶ vop-service ──▶ vop_service DB
                              │
                              └─ no valid certificate → refused here
```

### 9.2 Two doors

```mermaid
flowchart LR
    app(["Nostro app"])
    pay["payment-service<br/>Java"]
    vop["vop-service<br/>Node.js"]
    rvm["RVM"]
    janBank(["Jan's bank"])
    tomaszBank(["Tomasz's bank"])
    edge["Edge · Nginx<br/>checks who is calling"]
    app -- "pay Jan" --> pay
    pay -- "check the payee" --> vop
    vop -- "we ask" --> rvm
    rvm --> janBank
    tomaszBank -- "they ask" --> rvm
    rvm --> edge
    edge --> vop
```

- **Door 1** is for `payment-service`. The app never calls `vop-service` directly.
- **Door 2** is for other banks, only through the edge.

### 9.3 Where the names come from

```mermaid
flowchart LR
    acc["account-service<br/>owns the IBANs"]
    cus["customer-service<br/>owns the names"]
    kafka{{"Kafka<br/>events"}}
    vop["vop-service"]
    dir[("holder directory<br/>IBAN → names<br/>a copy")]
    acc -- "account opened or closed" --> kafka
    cus -- "name changed" --> kafka
    kafka -- "events" --> vop
    vop -- "updates" --> dir
```

- The owners post events. `vop-service` keeps its copy up to date.
- Other banks' questions never reach `account-service`.

### 9.4 Inside vop-service

```mermaid
flowchart LR
    subgraph WAYSIN ["Ways in"]
        api["Internal API<br/>for payment-service"]
        epcIn["EPC responder API<br/>for other banks"]
    end
    subgraph CORE ["Core"]
        guard["Guard<br/>within the limit?"]
        router["Router<br/>whose IBAN?"]
        matcher["Matcher<br/>does the name fit?"]
        evidence["Evidence<br/>write it down"]
    end
    subgraph WAYSOUT ["Ways out"]
        epcOut["EPC requester<br/>to the RVM"]
        pub["Event publisher<br/>to Kafka"]
    end
    db[("vop_service DB")]
    api --> guard
    epcIn --> guard
    guard -- "we ask" --> router
    guard -- "they ask" --> matcher
    router -- "this cell" --> matcher
    router -- "other bank or cell" --> epcOut
    epcOut -- "answer" --> evidence
    matcher --> evidence
    evidence --> pub
    matcher -. "reads" .-> db
    evidence -. "writes" .-> db
```

| Part | Its one job |
|---|---|
| **Guard** | Is this caller within its limit? |
| **Router** | Whose IBAN is it: this cell, another Nostro cell, or another bank? |
| **Matcher** | Does the name fit? One Matcher for both directions |
| **Evidence** | Write the check down, then answer |

The EPC's message format stays in the EPC boxes. The core speaks only Nostro's language.

### 9.5 The whole cell

```mermaid
flowchart LR
    app(["Nostro app"])
    subgraph CELL ["Nostro · cell PL"]
        pay["payment-service · Java"]
        comp["compliance-service · Java"]
        vop["vop-service · Node.js"]
        vdb[("vop_service DB")]
        acc["account-service"]
        cus["customer-service"]
        kafka{{"Kafka"}}
        audit["audit trail · FR-13"]
        edge["Edge · Nginx"]
        ledger["ledger-service<br/>no line, on purpose"]
    end
    subgraph OUTSIDE ["Outside Nostro"]
        rvm["RVM"]
        eds["EPC Directory Service"]
        banks(["Other banks<br/>and Nostro cell DE"])
    end
    app --> pay
    pay -- "check before SCA" --> vop
    pay -- "screening uses the result" --> comp
    vop --- vdb
    vop -- "we ask" --> rvm
    rvm --- banks
    banks -- "they ask" --> rvm
    rvm -- "they ask" --> edge --> vop
    eds -. "addresses" .-> rvm
    acc -. "events" .-> kafka
    cus -. "events" .-> kafka
    kafka -. "fills the copy" .-> vop
    vop -. "check done" .-> kafka
    kafka -. "fraud signals" .-> comp
    kafka -. "audit events" .-> audit
```

- Solid lines wait for an answer. Dotted lines are events.
- The ledger has **no line**: `vop-service` never touches money.

### 9.6 "We ask", step by step

```mermaid
sequenceDiagram
    autonumber
    participant App as Nostro app
    participant P as payment-service
    participant V as vop-service
    participant R as RVM and Jan's bank
    participant K as Keycloak
    participant L as ledger-service
    App->>P: pay 800 EUR to "Jan Nowk", IBAN PL61…
    P->>V: check the payee (Idempotency-Key)
    V->>R: is this IBAN Jan Nowk's?
    alt the bank answers within 5 seconds
        R-->>V: CLOSE MATCH, real name "Jan Nowak"
    else no answer within 5 seconds
        V->>V: NOT POSSIBLE (a timeout is not a "no")
    end
    V->>V: write the check log
    V-->>P: 201 · checkId · result
    P-->>App: show the result
    App->>P: the customer chooses "Jan Nowak"
    P->>K: SCA: 800 EUR to Jan Nowak
    K-->>P: signed
    P->>L: place a hold (money is touched only now)
    L-->>P: 201 · hold
```

The check runs before SCA. Money moves only after the customer has seen the answer and signed.

### 9.7 "They ask", step by step

```mermaid
sequenceDiagram
    autonumber
    participant T as Tomasz's bank
    participant R as RVM
    participant E as Edge (Nginx) of cell PL
    participant V as vop-service
    participant D as vop_service DB
    participant K as Kafka
    T->>R: is this IBAN Anna Kowalska's?
    R->>E: VoP request with a certificate
    E->>V: certificate OK, pass it on
    V->>V: Guard: is this bank within its limit?
    V->>D: read the copy by IBAN
    D-->>V: KOWALSKA ANNA, account open
    V->>V: Matcher: same words → MATCH
    V->>D: write the check log and the outbox row
    V-->>T: MATCH, within 1 second
    D-->>K: event: check done (no names)
```

One lookup, one written record, one answer. The event carries no names.

The full interactive picture: https://claude.ai/artifact/Pp5C2zmEeRiwgd9w6wLEY3 (private until shared).

---

# Part C · Build

## 10. Who calls vop-service

| Caller | What it does | Phase |
|---|---|---|
| `payment-service` | Asks before a Nostro customer confirms a transfer | V3 (Bruno plays it in V1) |
| Other banks, through the RVM | Ask about Nostro IBANs | V1 (simulated) |
| `account-service`, `customer-service` | Do not call it. Their data fills the holder directory | V2 (API), V4 (events) |
| `compliance-service` | Does not call it. Reads its check events | V4 |
| Back-office staff | Look up one check during a complaint, read-only | Later |

`vop-service` calls only: the RVM (or another cell's door), its own database and Kafka. **Never the ledger.**

## 11. Functional requirements

### FR-V1. Check a payee for a Nostro customer ("we ask") · V1 API, V3 in the payment flow

**Goal:** before a Nostro customer confirms a transfer, they learn whether the payee's name fits the IBAN.

| ID | Rule |
|---|---|
| BR-V1.1 | The check runs before the customer confirms (before SCA). |
| BR-V1.2 | Only `payment-service` calls it. Never the app. |
| BR-V1.3 | The request carries the IBAN, the name and an `Idempotency-Key`. The same key with the same request returns the first answer, without asking the bank again. The same key with a different request: `422 VOP1002`. |
| BR-V1.4 | The result is `MATCH`, `CLOSE_MATCH` (with the real name), `NO_MATCH` or `NOT_POSSIBLE` (with a reason). |
| BR-V1.5 | No answer within 5 seconds: `NOT_POSSIBLE`, reason `TIMEOUT`. Never `NO_MATCH`. |
| BR-V1.6 | Every result comes with `201`. `NOT_POSSIBLE` is a result, not an error. |
| BR-V1.7 | It never blocks a payment. `payment-service` stores the customer's choice with the `checkId`. |
| BR-V1.8 | If the customer changes the name or the IBAN, a new check is needed. |
| BR-V1.9 | The check log row is written before the answer goes back. The check is free. |

- **AC-V1.1** GIVEN `PL61 1090 1014 0000 0712 1981 2874` belongs to "Jan Nowak" WHEN the check says "Jan Nowak" THEN `201 MATCH`.
- **AC-V1.2** GIVEN the same account WHEN the check says "Jan Nowk" THEN `201 CLOSE_MATCH`, `suggestedName` "Jan Nowak".
- **AC-V1.3** GIVEN the same account WHEN the check says "Piotr Zieliński" THEN `201 NO_MATCH`, and no name in the answer.
- **AC-V1.4** GIVEN the bank stays silent WHEN 5 seconds pass THEN `201 NOT_POSSIBLE`, reason `TIMEOUT`, in under 6 seconds.
- **AC-V1.5** GIVEN a check with key `K1` was answered WHEN the same request comes again with `K1` THEN `200`, the same `checkId`; the bank was asked once.
- **AC-V1.6** GIVEN `K1` was used for "Jan Nowak" WHEN `K1` comes with "Anna Kowalska" THEN `422 VOP1002`.

### FR-V2. Answer another bank ("they ask") · V1

**Goal:** other banks get a fast, correct answer that shows no more than the law allows.

| ID | Rule |
|---|---|
| BR-V2.1 | The answer comes only from the holder directory. Nothing else is called while the bank waits. |
| BR-V2.2 | 95 of 100 answers leave Nostro within 1 second. |
| BR-V2.3 | Only callers with a valid certificate get in, at the edge. In V1 the simulator is trusted. |
| BR-V2.4 | Each bank has a limit of questions per minute (market profile). Above it, refused. |
| BR-V2.5 | `NO_MATCH` carries no name. `CLOSE_MATCH` carries the stored name; for a joint account, only the owner who matched. |
| BR-V2.6 | An unknown or closed Nostro IBAN: `NOT_POSSIBLE`, reason `ACCOUNT_NOT_FOUND`. |
| BR-V2.7 | The outside format is the EPC's. It is translated at the door; the core never sees it. |

`N1` is a Nostro IBAN that belongs to Anna Kowalska. `N9` is a Nostro IBAN that does not exist. (Nostro's bank code is an open point, §17.)

- **AC-V2.1** GIVEN `N1` WHEN a bank asks "Anna Kowalska" THEN `MATCH` within 1 second.
- **AC-V2.2** GIVEN `N1` WHEN a bank asks "Kowalska Anna" THEN `MATCH`.
- **AC-V2.3** GIVEN `N1` WHEN a bank asks "Ana Kowalska" THEN `CLOSE_MATCH` with "Anna Kowalska".
- **AC-V2.4** GIVEN `N1` WHEN a bank asks "Piotr Zieliński" THEN `NO_MATCH`, no name.
- **AC-V2.5** GIVEN a limit of 100 a minute WHEN a bank sends the 101st question THEN it is refused, and no lookup happens.
- **AC-V2.6** GIVEN `N9` WHEN a bank asks about it THEN `NOT_POSSIBLE`, reason `ACCOUNT_NOT_FOUND`.

### FR-V3. Route the question · V1

**Goal:** every question goes to the one place that can answer it.

| ID | Rule |
|---|---|
| BR-V3.1 | The route comes from the IBAN (country and bank code). Never from a field the caller fills in. |
| BR-V3.2 | A Nostro IBAN of this cell: the holder directory. No network. |
| BR-V3.3 | A Nostro IBAN of another cell: that cell's door, like any bank. Never its database (ledger FRD, BR-12.7). |
| BR-V3.4 | Any other bank: through the RVM. |
| BR-V3.5 | A bank that is not in the scheme: `NOT_POSSIBLE`, reason `NOT_IN_SCHEME`, at once. |
| BR-V3.6 | Nostro's bank codes per cell live in the market profile. |

- **AC-V3.1** GIVEN a cell-PL IBAN WHEN cell PL checks it THEN the answer comes from the directory, and the simulator got no question.
- **AC-V3.2** GIVEN a cell-DE IBAN WHEN cell PL checks it THEN the question goes to cell DE's door.
- **AC-V3.3** GIVEN a bank code that is not in the scheme WHEN it is checked THEN `NOT_POSSIBLE`, reason `NOT_IN_SCHEME`, in under 1 second.

### FR-V4. Match names · V1

**Goal:** the same pair of names always gets the same, fair answer, in both directions.

| ID | Rule |
|---|---|
| BR-V4.1 | Both names are cleaned the same way: case, spaces, punctuation, `ł` → `l`, `ż` → `z`, `ü` → `ue`. |
| BR-V4.2 | Word order does not count. |
| BR-V4.3 | A small typo or an initial: `CLOSE_MATCH`. |
| BR-V4.4 | Only a company's legal form differs: `CLOSE_MATCH`. |
| BR-V4.5 | The score runs from 0 to 1. The two lines are market profile settings, chosen on the test set. |
| BR-V4.6 | One Matcher for both directions. |
| BR-V4.7 | The test set (name pairs with the expected answers) runs on every rule change. |

- **AC-V4.1** Every row of the §7 table gives the answer in that table.
- **AC-V4.2** A rule change that changes an answer without being expected fails the build.

### FR-V5. Keep the holder directory fresh · V2 by API, V4 by events

**Goal:** the copy of IBAN → names is correct, so the answers are correct.

| ID | Rule |
|---|---|
| BR-V5.1 | Per IBAN: the holder names, the status (open or closed) and a version number. A copy; the owners stay the truth. |
| BR-V5.2 | V2: filled through the owners' APIs. V4: kept fresh by their events. |
| BR-V5.3 | An event already handled is skipped (the inbox). |
| BR-V5.4 | An event older than the stored version is ignored. |
| BR-V5.5 | Every night, the copy is compared with the owners. A difference: an alert and a rebuild. |
| BR-V5.6 | A closed account stops giving `MATCH` within 1 minute of its event. |

- **AC-V5.1** GIVEN `N1` opens for "Anna Kowalska" WHEN the event arrives THEN a bank's check for "Anna Kowalska" gives `MATCH`.
- **AC-V5.2** GIVEN Anna's name changes to "Anna Nowak" WHEN the event arrives THEN "Anna Kowalska" no longer gives `MATCH`.
- **AC-V5.3** GIVEN the same event arrives twice THEN the directory changes once.
- **AC-V5.4** GIVEN version 5 is stored WHEN a late event with version 4 arrives THEN it is ignored.
- **AC-V5.5** GIVEN a row was deleted by hand WHEN the nightly compare runs THEN it raises an alert, and the rebuild brings the row back.

### FR-V6. Keep the evidence · V1

**Goal:** for every check, Nostro can prove what was asked and what was answered.

| ID | Rule |
|---|---|
| BR-V6.1 | One row per check, both directions: time, direction, the other bank, the IBAN, the name asked, the result, the reason, `checkId`, `traceId`. |
| BR-V6.2 | Rows are only added. Never changed or deleted, except by the retention job. |
| BR-V6.3 | The row and its outbox row are written in one transaction. |
| BR-V6.4 | Rows are kept for a fixed time (market profile, open point), then deleted. |
| BR-V6.5 | The customer's choice is kept by `payment-service`, not here. |

- **AC-V6.1** Every check, including `NOT_POSSIBLE`, has exactly one row.
- **AC-V6.2** An `UPDATE` or `DELETE` on the check log by the app's database user fails.

### FR-V7. Protect names · V1

**Goal:** names appear only where the law requires.

| ID | Rule |
|---|---|
| BR-V7.1 | Limits per customer (we ask) and per bank (they ask), in the market profile. |
| BR-V7.2 | Names live only in the holder directory, the check log and a `CLOSE_MATCH` answer. |
| BR-V7.3 | Strange patterns (many `NO_MATCH` checks on one Nostro IBAN, many checks from one customer) send an event to `compliance-service` (V4). |

- **AC-V7.1** GIVEN a limit of 50 a minute WHEN customer `C-42` sends the 51st check THEN `429 VOP2001`.
- **AC-V7.2** GIVEN all AC-V1 and AC-V2 checks have run WHEN the logs are searched for the test names THEN none is found.

### FR-V8. Events and audit · V4

| ID | Rule |
|---|---|
| BR-V8.1 | One event per check: `vop.payee-check-completed.v1` with `checkId`, direction, result, reason, the other bank, time. No names. |
| BR-V8.2 | Audit events (FR-13) for: a change of a match line or a limit, a rebuild, a staff look-up. |

- **AC-V8.1** Every check produces exactly one event, with no name field.

### FR-V9. Business customers · later

- A company may be checked by an identification code, such as a VAT number, instead of its name.
- A company that sends many payments in one file may opt out of the check. The law allows this.

## 12. API (contract level)

### 12.1 Check a payee: `POST /api/v1/payee-verifications`

**Request**

| Field | Required / Optional | Type | Rule |
|---|---|---|---|
| `Idempotency-Key` (header) | Required | UUID | One per check; the same key on a retry |
| `customerId` | Required | String | The Nostro customer who pays (for the limit) |
| `payeeIban` | Required | String | A valid IBAN: country and check digits correct, no spaces |
| `payeeName` | Required | String | 1 to 70 characters |

```http
POST /api/v1/payee-verifications
Idempotency-Key: 6f1c2a8e-3b0d-4f61-9a8e-2d7c5b9e1a40
Content-Type: application/json

{
  "customerId": "C-42",
  "payeeIban": "PL61109010140000071219812874",
  "payeeName": "Jan Nowk"
}
```

**Response**

| Field | Required / Optional | Type | Value |
|---|---|---|---|
| `checkId` | Required | UUID | The id of this check. `payment-service` keeps it |
| `result` | Required | String | `MATCH`, `CLOSE_MATCH`, `NO_MATCH`, `NOT_POSSIBLE` |
| `suggestedName` | Optional | String | Only with `CLOSE_MATCH`. Not sent otherwise |
| `reason` | Optional | String | Only with `NOT_POSSIBLE`: `TIMEOUT`, `NOT_IN_SCHEME`, `ACCOUNT_NOT_FOUND`, `BANK_ERROR` |
| `route` | Required | String | `SAME_CELL`, `OTHER_CELL`, `OTHER_BANK` |
| `checkedAt` | Required | Instant | When the answer was decided (UTC) |

```http
HTTP/1.1 201 Created
Content-Type: application/json

{
  "checkId": "0b6f3e52-7c1a-4d2b-8f4e-9a1d2c3b4e5f",
  "result": "CLOSE_MATCH",
  "suggestedName": "Jan Nowak",
  "route": "OTHER_BANK",
  "checkedAt": "2026-12-19T10:15:30.123Z"
}
```

`201` for a new check. `200` with the same body for a retry with the same key and the same request.

### 12.2 Read one check: `GET /api/v1/payee-verifications/{checkId}`

`200` with the fields of 12.1, or `404 VOP3001`. Used by `payment-service` and, later, the back-office.

### 12.3 The door for other banks

It follows the **EPC VoP Inter-PSP API specification** (EPC103-24). Nostro does not design it. It receives the IBAN, the name (or an identification code), who asks and a time stamp. It returns one of the four answers. An adapter turns it into the same core call as 12.1.

## 13. Errors

The standard Nostro error shape (ledger FRD §8.3): the common `NOS` codes plus `VOP` codes. The first digit is the category: 1 validation, 2 business, 3 not found, 4 system.

| Case | HTTP | Code |
|---|---|---|
| A field is missing or breaks its rule | 400 | `NOS1000` |
| The body cannot be read | 400 | `NOS1001` |
| The IBAN's check digits are wrong | 400 | `VOP1001` |
| The same `Idempotency-Key` with a different request | 422 | `VOP1002` |
| Too many checks from this customer | 429 | `VOP2001` |
| Unknown `checkId` | 404 | `VOP3001` |
| Unexpected failure | 500 | `NOS4001` |

```http
HTTP/1.1 400 Bad Request
Content-Type: application/json

{
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
  "timestamp": "2026-12-19T10:15:30.123Z",
  "error": {
    "status": "400",
    "code": "VOP1001",
    "category": "VALIDATION",
    "details": [
      {
        "target": "body:payeeIban",
        "violation": "INVALID_CHECK_DIGITS",
        "message": "The IBAN check digits are wrong."
      }
    ]
  }
}
```

> [!warning] A slow bank is not an error
> A timeout towards another bank gives `201` with `NOT_POSSIBLE`. A `5xx` means `vop-service` itself failed.

## 14. Events

| Event | Sent by | Read by | Holds |
|---|---|---|---|
| `vop.payee-check-completed.v1` | `vop-service` | `compliance-service`, monitoring | `checkId`, direction, result, reason, the other bank, time. No names |
| Account opened or closed | `account-service` | `vop-service` | IBAN, holder ids, status, version |
| Name changed | `customer-service` | `vop-service` | Customer id, legal name, version |

Topic names follow the blueprint pattern `{domain}.{event}.v{n}`; the last two are agreed with their owners. Events can arrive twice or late; the reader handles both (FR-V5).

## 15. Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-V1 | **Speed.** They ask: 95 of 100 answers within 1 second. Same cell: within 100 ms. We ask: never more than 5 seconds waiting for another bank. |
| NFR-V2 | **Always on.** 24 hours a day, 7 days a week. Instant payments never stop. |
| NFR-V3 | **No money.** No calls to the ledger. |
| NFR-V4 | **Privacy.** Names only in the three places of BR-V7.2. |
| NFR-V5 | **Data stays in its market.** One `vop-service` and one database per cell. |
| NFR-V6 | **The same contracts as every Nostro service.** The standard error, `traceId`, OpenAPI, idempotency. |
| NFR-V7 | **Visible.** Metrics: answer time, the share of each answer, timeouts per bank, refused callers. |
| NFR-V8 | **Settings as data.** Match lines, limits, schemes on or off, bank codes and retention live in the market profile. |

---

# Part D · Plan

## 16. Phases

| Step | What | Needs first |
|---|---|---|
| **V1 (now)** | The Matcher and its test set, both doors, the check log, the limits. The `rail-simulator` plays the RVM and the banks; Bruno plays `payment-service`. The directory comes from a seed file. | Nothing |
| **V2** | The directory is filled from `account-service` and `customer-service` through their APIs. | Those two services |
| **V3** | `payment-service` asks before SCA. "Pay anyway" after `NO_MATCH` needs a clear confirm. | `payment-service` |
| **V4** | Events keep the directory fresh. Check events reach compliance and the audit trail. | Kafka (FR-10), the audit trail (FR-13) |
| **V5** | One `vop-service` per cell, each with its own door in the EPC directory. The real network. | The cells (epic E6) |
| **Later** | Companies (FR-V9). The złoty scheme, when Polish law sets it. | — |

## 17. Scope, decisions, open points

**Out of scope:** moving money; saved and trusted payees; the real EPC network until V5; fraud scoring (`compliance-service`'s job).

**Assumptions:** Nostro joins the EPC VoP scheme and uses one RVM. Every Nostro account has an IBAN from `account-service`. One cell has one `vop-service` and one database.

**Decisions to take**

| # | Decision | Recommendation |
|---|---|---|
| D-V1 | Java moves money; Node.js checks, shows and talks. | **Yes** |
| D-V2 | `vop-service` is the Node.js developer's first own service. | **Yes** |
| D-V3 | NestJS with TypeScript in strict mode. | **Suggest it**; the developer decides |
| D-V4 | Word order counts as `MATCH`, not `CLOSE_MATCH`. | **Yes**; change it if the test set says so |
| D-V5 | This FRD is the base for the first tickets. | **Yes** |

**Open points:** Nostro's made-up bank code per cell · the numbers for the two match lines · the limits per customer and per bank · how long the check log is kept · who builds `account-service`.

## 18. Handing the service over

**Give the new developer:** this FRD and the diagram page.

**First meeting, about 30 minutes:**
1. The rent story (§1).
2. The parts of an IBAN (§2).
3. The four answers (§3).
4. The two directions, drawn on paper (§4).
5. The pictures in §9.2 to §9.5.
6. The golden rules, and what the service never touches (§8).

**First tasks, in order:**
1. Read Parts A and B. Explain the two directions back in 5 minutes.
2. The skeleton: NestJS, TypeScript strict, Docker, its own database, a health endpoint.
3. The Matcher, with the §7 table as its first test set (FR-V4).
4. "They ask" against the seed directory, with the check log (FR-V2, FR-V6).
5. "We ask" against the `rail-simulator` (FR-V1, FR-V3).

The team rules stay the same: FRD first, then tickets. One ticket, one PR. Cross review. "What I learned" in every PR.

## 19. Change history

| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-19 | First draft. |
| 0.2 | 2026-12-19 | The words in the pictures added (RVM, certificate, edge, cell, Kafka, outbox, holder directory, the three records). |
| 0.3 | 2026-12-19 | Rewritten shorter: one-minute summary, golden rules, tables instead of long text, one check block, rules as tables. Nothing in the requirements was dropped. |
