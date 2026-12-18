# Discussion: cards, card processors and PCI DSS in Nostro

- **Date:** 2026-12-18
- **Raised by:** Agshin. Goal: real industry knowledge of card processing, card processors (such as Pismo), ISO 8583 and PCI DSS, by building them in Nostro.
- **Status:** 🟡 **Partly decided.** D1 and D2 (the ledger side) are decided on 2026-12-18; D3–D6 (the card side) are still open. See §12.
- **Written into:** ledger FRD v2.3 (FR-8 rewritten with D1 and D2; BR-8.9 is the only exception to BR-2.9). Still to write: an FRD for `card-service` (after D3–D6).
- **Tickets:** none yet. Planned epic **E7 Cards**, created in Jira after the decisions.
- **Builds on:** blueprint §8.5 and ADR-009 (cards through an external processor), FRD FR-8 (holds), FR-10 (events), FR-11 (reconciliation), FR-13 (audit), the multi-market discussion of 2026-12-13, and the 2026-10-15 decision "every part of Nostro is its own service".

## How to use this document

| Part | What it is | When to read it |
|---|---|---|
| §1–§7 | **The knowledge:** how card payments work, ISO 8583, PCI DSS, processors, the accounting, and what cards demand from a ledger | Once, now. Again before each card ticket. |
| §8–§10 | **The Nostro design proposal** | When we discuss the decisions |
| §11 | **The plan:** what we build, in which phase, after what | Whenever you ask "what is next for cards?" |
| §12 | **Decisions to take** before any ticket | At the discussion |
| §13–§16 | Traps, skills, glossary, references | Any time |

## The idea in one line

Nostro is the **issuer**: the bank of the person who holds the card. Like a real neobank, Nostro **buys** card processing from an external **processor** (Pismo is one), as our blueprint already decided (ADR-009). The **ledger stays the only master of the money.** Building cards teaches real holds, money we cannot refuse, card-style idempotency, matching, settlement accounting and PCI DSS. **ISO 8583** lives in a processor simulator that we build for offline runs and tests.

---

## 1. Who takes part in a card payment

| Party | Who it is | Examples | Where in Nostro |
|---|---|---|---|
| **Cardholder** | The person who pays with the card | our customer | `customer-service`, `account-service` |
| **Merchant** | The shop | a supermarket, an online shop | outside |
| **Acquirer** | The merchant's bank or payment provider. It sends the merchant's card payments into the card network. | Adyen, Stripe, PayU, Worldline | outside |
| **Scheme** (card network) | Visa or Mastercard. It sets the rules, carries the messages and moves the money between banks once a day. | Visa, Mastercard | outside |
| **Issuer processor** | A company that runs the card systems for a bank: card data, connection to the scheme, authorizations, clearing files, disputes | Pismo (owned by Visa since 2024), Marqeta, Enfuce, Thredd | external; **simulated** in Nostro (§8) |
| **Issuer** | The bank that gave the card to the cardholder | **Nostro** | `card-service` + `ledger-service` |
| **Settlement bank** | The bank account the issuer uses to pay the scheme each day | the sponsor bank | `BANK:SETTLEMENT:PLN` (FR-11) |

Three more words you need from the start:

- **PAN** (Primary Account Number): the long card number, 13 to 19 digits, most often 16. Its last digit is a check digit (the **Luhn** check), so a wrong digit is caught at once.
- **BIN** (Bank Identification Number, also called IIN): the first 6 to 8 digits of the PAN. They say which issuer the card belongs to. A young bank often uses the BIN of a licensed "BIN sponsor" bank until it becomes a scheme member itself.
- **MCC** (Merchant Category Code): 4 digits that say what kind of shop it is. Examples: `5411` grocery store, `5812` restaurant, `5541` fuel station, `7011` hotel, `7512` car rental, `7995` gambling, `6011` cash machine (ATM).

---

## 2. The life of one card payment

Most card purchases with Visa and Mastercard use **two messages** ("dual message"): first an **authorization**, later a **clearing** record. Some networks, and many cash machines, use **one message** that does both ("single message", ISO 8583 `0200`).

```mermaid
sequenceDiagram
    autonumber
    participant M as Merchant
    participant AQ as Acquirer
    participant S as Scheme (Visa/Mastercard)
    participant P as Issuer processor
    participant C as Nostro card-service
    participant L as Nostro ledger
    Note over M,L: Day 0: authorization (seconds)
    M->>AQ: card payment 40.00 PLN
    AQ->>S: 0100 authorization request
    S->>P: 0100 authorization request
    P->>C: "approve 40.00?" (JSON)
    C->>L: place hold 40.00 on the customer
    L-->>C: hold placed
    C-->>P: approve (00)
    P-->>S: 0110 approved
    S-->>AQ: 0110 approved
    AQ-->>M: "approved"
    Note over M,L: Day 1: clearing (a file, once a day)
    AQ->>S: clearing record 44.00 (with tip)
    S->>P: clearing file
    P->>C: clearing event 44.00
    C->>L: capture the hold with 44.00
    Note over M,L: Day 1 or 2: settlement (money between banks)
    S->>P: settlement report (net, minus interchange)
    P->>C: settlement event
    C->>L: book the payment to the scheme and the interchange income
```

### 2.1 Authorization (online, in seconds)

The question is: **"May this card pay this amount here, now?"** The issuer checks, in this order:

1. **The card:** it exists, it is active, it is not frozen, lost, stolen or expired.
2. **The card controls:** online payments allowed, contactless allowed, this MCC allowed (for example, gambling blocked), this country allowed.
3. **The limits:** per payment, per day, per month.
4. **Fraud signals** (later): unusual country, unusual amount, many tries.
5. **The money:** the available balance covers the amount.

If everything is fine, the issuer **holds** the money and answers "approved" (response code `00`). Otherwise it answers with a decline code, for example `51` (not enough money).

**Time:** the whole round trip, from the shop to the bank and back, takes a few seconds at most. The bank's own share is far less. If the bank is too slow or down, the scheme or the processor decides **on the bank's behalf** ("stand-in", §2.5) and tells the bank later.

### 2.2 Clearing (later, as a file)

Usually the next day, the acquirer sends the **final** amount. It is often **not** the authorized amount:

- a tip at a restaurant,
- a hotel bill that grew during the stay (sometimes with an "incremental authorization" in between),
- a fuel pump that authorized a fixed amount but filled less,
- a payment in another currency, cleared at a newer exchange rate,
- an online order shipped in two parcels (two clearing records for one authorization).

The issuer **matches** the clearing record to its hold, books the real money movement, and closes the hold. A clearing record **without** a matching hold (an offline payment, or a hold that already expired) is still booked. This is called a **force post**.

### 2.3 Settlement (once a day)

The scheme adds up everything per bank and per currency, and moves the **net** amount between the banks. The issuer pays the scheme for its customers' purchases **minus the interchange**:

- **Interchange:** a small fee that the issuer earns on each purchase, paid by the acquirer's side. In the EU it is capped by the Interchange Fee Regulation (EU) 2015/751: **0.2 %** for consumer debit cards and **0.3 %** for consumer credit cards.
- **Scheme fees:** what Visa or Mastercard charges the issuer for using the network. They come on a separate invoice.

### 2.4 Hold expiry

If no clearing arrives within a set time, the hold **expires** and the money is free again. The time depends on the scheme and the MCC: often about **7 days**, and up to about **30 days** for hotels and car rental. A hold that never expires keeps the customer's money blocked forever. That causes complaints and is against the scheme rules.

### 2.5 The exceptions (where the real knowledge is)

| Exception | What happens | What the issuer must do |
|---|---|---|
| **Reversal** | The sale is cancelled, or the terminal got no answer in time and cancels by itself ("timeout reversal"). ISO 8583 `0400`. Can be full or partial. | Release the hold (or the part of it). A reversal for an authorization we never saw is answered "OK" and nothing else happens. |
| **Refund** | The merchant gives money back. It arrives as a clearing record with a **credit**, often with no authorization before it. | Book money **to** the customer. |
| **Chargeback** | The customer disputes a payment ("I did not buy this", "the goods never came"). The issuer claims the money back through the scheme, with a reason code, usually within up to 120 days. The acquirer may answer ("representment"); the scheme may decide at the end ("arbitration"). | A dispute workflow, a provisional credit to the customer, and the accounting for each step. **Later** (§11). |
| **Stand-in** (STIP) | The bank is down or too slow. The scheme or the processor decides with simple rules, then sends the bank an **advice** (`0120`, `0420`). | **Accept and book it**, even if the customer had no money (§7.2). |
| **Incremental authorization** | A hotel extends the stay and asks for more. | Grow the existing hold. |
| **Cash at an ATM** | MCC `6011`, processing code `01`, often a fee, often a single message. | **Later** (§11). |

---

## 3. ISO 8583 in short

**What it is:** the international standard for card messages between the acquirer, the scheme, the processor and the issuer. It has versions from **1987**, 1993 and 2003; the **1987** one is the most used. Each scheme speaks its **own dialect** of it (Visa and Mastercard each have their own specifications), so "ISO 8583" means a family of very similar formats, not one exact format.

A message has three parts: the **MTI**, the **bitmap**, and the **data elements**.

### 3.1 MTI (Message Type Indicator)

Four digits. Each digit has a meaning:

| Digit | Means | Values |
|---|---|---|
| 1 | Version | `0` = 1987, `1` = 1993, `2` = 2003 |
| 2 | Class | `1` authorization, `2` financial, `4` reversal and chargeback, `5` reconciliation, `8` network management |
| 3 | Function | `0` request, `1` response, `2` advice (already done, just telling you), `3` advice response |
| 4 | Origin | `0` acquirer, `1` acquirer repeat, `2` issuer, `3` issuer repeat |

The messages you meet most:

| MTI | Name | Meaning |
|---|---|---|
| `0100` / `0110` | Authorization request / response | "May this card pay?" / "yes" or "no" |
| `0120` / `0130` | Authorization advice / response | "It was already approved for you (stand-in)" |
| `0200` / `0210` | Financial request / response | Single message: authorization and money movement in one (ATM, PIN debit) |
| `0400` / `0410` | Reversal request / response | "Cancel that one" |
| `0420` / `0430` | Reversal advice / response | "It was already cancelled" |
| `0800` / `0810` | Network management | Sign-on, echo test (is the line alive?), key change |

### 3.2 Bitmap

A list of 64 yes/no bits right after the MTI. Bit *n* = 1 means "data element *n* is in this message". If bit 1 is set, a second bitmap follows for elements 65 to 128. So the receiver reads the bitmap first, then knows which fields to read.

### 3.3 The data elements you need first

| DE | Name | Example | Note |
|---|---|---|---|
| 2 | PAN | `4111111111111111` | Card data, PCI (§4) |
| 3 | Processing code | `000000` | First two digits: `00` purchase, `01` cash, `20` refund, `30` balance inquiry |
| 4 | Transaction amount | `000000004000` | 12 digits, **minor units**, no decimal point: 40.00 |
| 6 | Cardholder billing amount | `000000017200` | The amount in the **card's** currency when the shop's currency is different |
| 7 | Transmission date and time | `1218103000` | MMDDhhmmss, in UTC |
| 11 | STAN (System Trace Audit Number) | `000123` | A counter set by the sender |
| 14 | Expiry date | `2912` | YYMM |
| 18 | MCC | `5812` | Merchant category |
| 22 | POS entry mode | `071` | How the card was read: for example `05` chip, `07` contactless, `01` typed in, `90` magnetic stripe |
| 32 | Acquiring institution ID | `123456` | Who sent it |
| 35 | Track 2 data | — | **Sensitive authentication data.** Never stored after authorization (§4). |
| 37 | RRN (Retrieval Reference Number) | `234512345678` | A reference for later questions |
| 38 | Authorization ID response | `A1B2C3` | The approval code the issuer gives |
| 39 | Response code | `00` | §3.4 |
| 41 / 42 | Terminal ID / Merchant ID | `TERM0001` | Which terminal, which merchant |
| 43 | Merchant name and location | `CAFE ANNA WARSZAWA PL` | Shown on the customer's statement |
| 49 | Transaction currency | `985` | **Numeric** ISO 4217: `985` PLN, `978` EUR, `840` USD |
| 51 | Billing currency | `985` | The card's currency |
| 52 | PIN block | — | **Sensitive.** Encrypted; never stored (§4). |
| 55 | Chip (EMV) data | — | The chip's cryptogram that proves the card is real |
| 90 | Original data elements | — | In a reversal: points to the original message (MTI, STAN, time, acquirer) |

**Two hidden points:**

- **Amounts are minor units**, exactly like our ledger (`"40.00"` → `4000`). JPY has no decimals, BHD has three. The number of decimals comes from the currency, as in our FRD §2.8.
- **The currency is a number**, not letters: `985`, not `PLN`. Nostro uses letters. The mapping is fixed (ISO 4217); Java gives it with `Currency.getNumericCode()`. A wrong mapping books money in the wrong currency.

### 3.4 Response codes (DE39) you must know

| Code | Meaning |
|---|---|
| `00` | Approved |
| `05` | Do not honour (a general "no") |
| `14` | Invalid card number |
| `41` | Lost card (the terminal should keep it) |
| `43` | Stolen card (the terminal should keep it) |
| `51` | Not enough money |
| `54` | Expired card |
| `55` | Wrong PIN |
| `57` | This kind of payment is not allowed for this card |
| `61` | Over the amount limit |
| `62` | Restricted card |
| `65` | Over the count limit (Mastercard also uses it for "strong customer authentication required") |
| `91` | Issuer not available |
| `96` | System error |

### 3.5 How messages are identified and matched

- **One message** is identified by DE11 (STAN) + DE7 (time) + DE32 (acquirer). This is the card world's **idempotency key**. The same `0100` can arrive twice (the sender repeats when it gets no answer); the second one must give the **same** answer and must not place a second hold.
- **A reversal** carries DE90, which points to the original message.
- **A clearing record** has no single ID shared with the authorization. Matching uses the approval code (DE38), the RRN (DE37), the scheme's own trace ID (Visa Transaction ID, Mastercard Trace ID), the card, the amount and the dates. In disputes, the **ARN** (Acquirer Reference Number, 23 digits, in the clearing record) is the key.

### 3.6 An example, written out

```text
0100  authorization request
  DE2   4111111111111111        (PAN, test card)
  DE3   000000                  (purchase)
  DE4   000000004000            (40.00)
  DE7   1218103000              (18 Dec, 10:30:00 UTC)
  DE11  000123                  (STAN)
  DE18  5812                    (restaurant)
  DE22  071                     (contactless)
  DE32  123456                  (acquirer)
  DE41  TERM0001
  DE49  985                     (PLN)

0110  authorization response
  (the same DE2, DE3, DE4, DE7, DE11, DE32, DE41, DE49)
  DE38  A1B2C3                  (approval code)
  DE39  00                      (approved)
```

### 3.7 The tool

**jPOS** is the standard open-source Java library for ISO 8583: `ISOMsg` (a message), packagers (`GenericPackager` with an XML file that describes the dialect), channels (how bytes go over TCP), `ISOServer` and `QMUX` (matching answers to requests), and the `Q2` container. Its license is AGPL v3 (a commercial license exists). That is fine for learning; a company must check it.

### 3.8 Why modern processors hide it

Pismo, Marqeta, Lithic and Stripe Issuing speak ISO 8583 **towards the schemes**, and **JSON** towards the bank: an API to manage cards, a **real-time decision call** for authorizations (Marqeta calls it "JIT Funding", Stripe Issuing "authorization requests", Lithic "Auth Stream Access"), and **events** for everything else. That is why Nostro's main card integration is JSON, and ISO 8583 lives in our processor simulator (§10).

---

## 4. PCI DSS in short

**What it is:** the Payment Card Industry Data Security Standard. Visa, Mastercard and the other schemes set it up together (the PCI Security Standards Council). **Everyone who stores, processes or sends card data** must follow it: merchants, processors and banks. The current version is **4.0.1**; the new requirements of 4.0 became mandatory on 31 March 2025.

### 4.1 Which data it protects

| Kind | What | Rule |
|---|---|---|
| **Cardholder data** | The PAN, and with it the cardholder's name, the expiry date and the service code | May be stored only when needed, and the PAN must be unreadable wherever it is stored |
| **Sensitive authentication data (SAD)** | The full magnetic stripe or chip data (DE35), the card verification code (CVV2, CVC2), the PIN and the PIN block (DE52) | **Never stored after the authorization, not even encrypted** (Requirement 3.3.1) |

### 4.2 The 12 requirements, in plain words

1. Network security controls (firewalls, separate network zones)
2. Secure configurations (no default passwords, no unused services)
3. Protect stored account data
4. Protect card data sent over open networks (strong TLS)
5. Protect against malware
6. Build and maintain secure systems and software
7. Give access to card data only to those who need it
8. Identify every user and authenticate strongly (multi-factor)
9. Restrict physical access
10. Log and monitor all access to card data
11. Test security regularly
12. Have security policies and a security program

### 4.3 The rules that matter most to a developer

- **No SAD after authorization**, ever (3.3.1). Not in the database, not in logs, not in a queue, not "only for a moment".
- **The PAN is unreadable wherever it is stored** (3.5.1): a token, strong encryption, truncation, or a keyed hash.
- **The PAN is masked when shown:** at most the BIN and the last four digits (3.4.1). Example: `411111******1111`.
- **Logs never contain a full PAN.** This is the most common real-world leak: a request body logged "for debugging".
- **Keys are kept apart from the data.** Real banks use an **HSM** (Hardware Security Module) for PINs, CVV checks and chip cryptograms.
- **Scope:** every system that stores, processes or sends card data, and every system connected to them, is in the **cardholder data environment (CDE)**. The best design keeps the CDE **small**: replace the PAN with a token at the very first step, and keep card data in one separate zone.

### 4.4 A note on "SAQ A"

The blueprint says our scope shrinks to "SAQ-A-like" requirements. **SAQ A** is a self-assessment form for **merchants** that send all card handling to a provider. For a bank the same idea applies: keep the card data at the processor, show the card number to the customer only through the processor's secure display, and store only a token. Our bank side then stays almost out of scope.

---

## 5. Card processors, Pismo, and how banks connect to them

### 5.1 What a processor does for the bank

- Connects to Visa and Mastercard (certified, which takes months for a bank on its own).
- Stores the card data in its own PCI zone, and gives the bank tokens.
- Runs the card life: create, activate, freeze, replace, close; the PIN; the physical card production.
- Takes the authorizations: decides itself with the bank's rules, or **asks the bank** in real time.
- Reads the clearing files and settlement reports, and turns them into events for the bank.
- Gives tools for disputes. For credit cards: statements, interest and minimum payments.

### 5.2 Two ways to work with a processor

| Model | Who decides an authorization | Who is the master of the balance | Fits Nostro? |
|---|---|---|---|
| **Processor-led** | The processor, with the balance and limits it keeps | The processor; the bank copies it | No: two masters of the money |
| **Bank-led** | The bank's core, asked in real time for each authorization | **The bank's ledger** | **Yes.** Our ledger is the only master of the money. |

### 5.3 Pismo

- Founded in Brazil in 2016; cloud-native (built on AWS), API-first and event-driven.
- Offers core banking, card issuing and processing (credit, debit, prepaid) and payments.
- **Owned by Visa since 2024.**
- **How to learn it honestly:** read its public developer documentation and map its concepts to ours (§5.4). Real hands-on use usually needs a client's or partner's sandbox. In a CV, the honest wording is "built a Pismo-style processor integration", not "worked with Pismo".
- We do **not** copy Pismo's exact API names into Nostro. We build to the **pattern**, which all processors share, and we write "modelled on processors like Pismo".

### 5.4 The typical processor data model, mapped to Nostro

Processors use similar concepts. Check Pismo's documentation for its exact names.

| Processor concept | Meaning | In Nostro |
|---|---|---|
| Organization / tenant | One client bank on the platform | Nostro (one per market cell) |
| Program | A card product with its rules (debit, PLN, limits) | A card product in `card-service` |
| Account | Where the money of a card is counted | The customer's bank account; the money is in the ledger (`CUST:{id}:AVAILABLE` and `HELD`) |
| Customer | The person | `customer-service` |
| Card | A plastic or virtual card linked to an account | A card record in `card-service`: token, last 4 digits, expiry, status |
| Authorization | A request to pay, with its decision | An authorization record in `card-service` + a **hold** in the ledger |
| Transaction / clearing | The final money movement | A **capture** of the hold (a ledger entry) |
| Statement | The list of movements | FR-6 statement |
| Events | Messages about everything that happened | Inbound events to `card-service`; our own events through FR-10 |

### 5.5 Integration patterns (industry standard)

| Pattern | What it means | Where Nostro already has it |
|---|---|---|
| **Port and adapters** | `card-service` talks to an interface (`CardProcessor`); each processor is one adapter behind it. Changing processors changes one adapter. | The `ComplianceRules` strategy (NST-40) |
| **Real-time decision call** | The processor asks "approve?" and waits a short time. Too slow means stand-in. | — (new) |
| **Events, at least once** | Every event can arrive more than once. | FR-10, BR-10.3 |
| **Idempotent consumer** | An "inbox" table with each event's ID; a second copy is skipped. | The `Idempotency-Key` table (NST-15) |
| **Out-of-order events** | A clearing event can arrive before the authorization event. Keep a state per authorization, and park what comes too early. | — (new) |
| **Signed webhooks** | Each call carries an HMAC signature and a timestamp; an old or unsigned call is refused. | — (new) |
| **Retries and dead letters** | Failed events are retried with growing waits, then parked for a human. | — (new) |
| **Daily reconciliation** | The processor's daily report is compared with our records. | FR-9, FR-11 |
| **Contract tests** | The simulator and `card-service` prove they agree on the messages (for example with Pact). | — (new; part of the testing path) |
| **One master of the money** | The ledger owns balances; the processor owns cards and network messages. | Blueprint, FRD §1 |

---

## 6. Money and accounting: a worked example

### 6.1 The accounts

| Account | Type | Meaning | New? |
|---|---|---|---|
| `CUST:A:AVAILABLE` | Liability | What customer A can spend | exists (FRD) |
| `CUST:A:HELD` | Liability | A's money blocked by holds | planned (FR-8, blueprint) |
| `BANK:CARD:SETTLEMENT:PLN` | Liability | What we owe the scheme for cleared card payments, until settlement | **new** |
| `BANK:SETTLEMENT:PLN` | Asset | Our money at the settlement bank | exists |
| `BANK:INCOME:INTERCHANGE:PLN` | Income | Interchange we earn | **new** |
| `BANK:EXPENSE:SCHEME_FEES:PLN` | Expense | Fees we pay Visa or Mastercard | **new** |

The **available balance** is what the customer can spend (`AVAILABLE`). The **book balance** is `AVAILABLE` + `HELD`. Banks show both.

### 6.2 One restaurant payment, step by step

Start: A has 100.00 available.

| Step | Entry (D = debit, C = credit) | A available | A held | A book |
|---|---|---|---|---|
| 0. Start | — | 100.00 | 0.00 | 100.00 |
| 1. Authorization 40.00 → hold H1 | D `CUST:A:AVAILABLE` 40.00 / C `CUST:A:HELD` 40.00 | 60.00 | 40.00 | 100.00 |
| 2. Clearing 44.00 (4.00 tip) → capture H1 | D `CUST:A:HELD` 40.00, D `CUST:A:AVAILABLE` 4.00 / C `BANK:CARD:SETTLEMENT:PLN` 44.00 | 56.00 | 0.00 | 56.00 |
| 3. Settlement (interchange from the scheme's report: 0.09) | D `BANK:CARD:SETTLEMENT:PLN` 44.00 / C `BANK:SETTLEMENT:PLN` 43.91, C `BANK:INCOME:INTERCHANGE:PLN` 0.09 | 56.00 | 0.00 | 56.00 |

Every entry is balanced on its own, so FR-2 can book all of it.

### 6.3 The other cases

| Case | Entry |
|---|---|
| **Reversal** before clearing (H1 released) | D `CUST:A:HELD` 40.00 / C `CUST:A:AVAILABLE` 40.00 |
| **Expiry** (no clearing in time) | the same as a reversal; the hold is marked "expired" |
| **Partial capture** of 35.00 | D `CUST:A:HELD` 40.00 / C `BANK:CARD:SETTLEMENT:PLN` 35.00, C `CUST:A:AVAILABLE` 5.00 |
| **Force post** 25.00 with no hold, while A has 10.00 | D `CUST:A:AVAILABLE` 25.00 / C `BANK:CARD:SETTLEMENT:PLN` 25.00 → **A becomes −15.00.** Needs decision D2 (§7.2). |
| **Refund** of 44.00 | D `BANK:CARD:SETTLEMENT:PLN` 44.00 / C `CUST:A:AVAILABLE` 44.00 |

**Hidden point:** we never calculate the interchange ourselves. The scheme calculates it per payment and rounds it; we **book the scheme's numbers**. If we calculate our own, the cents never match the bank statement.

---

## 7. What cards demand from the ledger (the deep part)

### 7.1 Real holds: "two-phase transfers"

Today FR-8 is only two pots (AVAILABLE → HELD). That keeps the balances right, but it does not say **which** payment each blocked amount belongs to. Cards need each hold as its **own record**:

| Field | Meaning |
|---|---|
| hold ID | Our ID for this hold |
| account | Which customer account it blocks |
| amount | What was blocked |
| captured so far | What clearing has taken from it |
| status | `PENDING`, `PARTIALLY_CAPTURED`, `CAPTURED`, `RELEASED`, `EXPIRED` |
| expires at | When it frees itself |
| caller's reference | The processor's authorization ID, to find it again |

The moves:

- **place:** AVAILABLE → HELD, and a new record (idempotent, like every money call);
- **capture:** take from the hold, all or part; more than once is allowed (two parcels); more than the hold is booked too (the extra comes from AVAILABLE, §7.2);
- **release:** HELD → AVAILABLE for what is left (a reversal);
- **expire:** a job releases holds whose time is over.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING: place
    PENDING --> PARTIALLY_CAPTURED: capture part
    PARTIALLY_CAPTURED --> PARTIALLY_CAPTURED: capture part
    PENDING --> CAPTURED: capture all
    PARTIALLY_CAPTURED --> CAPTURED: capture the rest
    PENDING --> RELEASED: release (reversal)
    PARTIALLY_CAPTURED --> RELEASED: release the rest
    PENDING --> EXPIRED: time is over
    PARTIALLY_CAPTURED --> EXPIRED: time is over
    CAPTURED --> [*]
    RELEASED --> [*]
    EXPIRED --> [*]
```

**Industry reference:** the TigerBeetle ledger calls these **pending transfers**, with "post", "void" and a timeout; every card processor has the same moves. The ledger still knows nothing about cards: a hold is a general feature, and the SEPA holds of FR-8 use it too.

**Tolerance, a hidden point:** schemes allow some clearing amounts to be higher than the authorization (for example a tip at a restaurant, up to a limit). The issuer **books** the clearing in any case; the tolerance only decides whether the issuer may **dispute** the difference later. So the tolerance is a `card-service` rule for disputes, not a ledger rule.

### 7.2 Money we cannot refuse

A clearing record, a stand-in advice and an offline payment **must be booked**, even if the customer has no money left. The issuer can dispute them later, but it cannot refuse to book them. This clashes with our rule **BR-2.9** ("customer accounts never go below 0").

What real banks do: allow a **negative** balance **only** for these cases, mark the account, block new card spending until the balance is positive again, and start a collection process.

The proposal for Nostro (decision D2):

- The ledger allows a negative balance only for business types on a short, fixed list (for example "card clearing without enough money").
- Only `card-service` may use them. Later, Keycloak proves who the caller is.
- After such an entry, the ledger publishes an event "account overdrawn" (FR-10); `card-service` restricts the card; a back-office case is opened.
- Every authorization still follows BR-2.9 strictly: **we never approve money the customer does not have.**

### 7.3 Idempotency, card style

| Situation | Correct behaviour |
|---|---|
| The same authorization arrives twice | Same answer, one hold only. The key is the processor's authorization ID (JSON face) or DE11 + DE7 + DE32 (ISO 8583 face). |
| A reversal for an authorization we never saw | Answer "OK", record it, change nothing. |
| An authorization arrives **after** its own reversal | Do not place a hold. |
| Our answer was late, so the terminal sent a timeout reversal | The reversal releases the hold we placed. |
| The same clearing record arrives twice | One capture only (inbox table, §5.5). |

It is the same lesson as our `Idempotency-Key` (NST-12, NST-15), in a new shape: here the key is built from the message, not sent in a header.

### 7.4 Speed and hot accounts

- The decision must be fast: check the card and limits from our own database, place the hold, answer. **No call to another system while a database row is locked** (FRD §8.4.4).
- If the ledger does not answer in time, `card-service` declines with `91` ("issuer not available"). **We never approve without a hold.**
- **Design insight:** an authorization touches only the **customer's** accounts (AVAILABLE → HELD). The bank's side (`BANK:CARD:SETTLEMENT:PLN`) is touched only at **clearing**, which comes in batches. If authorizations booked to the bank's account, that account would be locked by every card payment in the country: the "hot account" problem of NST-16.
- We measure the decision time under load with k6 (NST-37).

### 7.5 Matching and reconciliation

- Clearing is matched to holds with several fields (§3.5). Unmatched clearing is force-posted (§7.2); unmatched holds expire (§2.4).
- Every day we compare **three lists**: authorizations, clearing records, and the settlement report. Each difference goes to a suspense account (`BANK:SUSPENSE:PLN`, FRD glossary) for a human. This is the same job as FR-9 and FR-11, for cards.

### 7.6 Another currency (later)

A PLN card used in Germany: the shop charges EUR (DE4, DE49), the card is billed in PLN (DE6, DE51) at the scheme's rate. At clearing the rate may be newer, so the PLN amount changes. Banks also add an FX fee. **The first version is PLN only** (decision D5).

### 7.7 Holds in the customer's statement (FR-6)

With the pots, placing and releasing a hold are entries on the customer's `AVAILABLE` account. If the statement (FR-6) shows them as normal lines, the customer sees "−40.00 hold", "+40.00 release", "−44.00 payment", which is confusing. Banks show open authorizations as a separate **pending** list, and only the final payment as a statement line. So L1 also decides how FR-6 shows hold steps: for example, the statement leaves out the hold business types, and a new read lists the open holds of an account ("pending").

---

## 8. The proposed Nostro design

```mermaid
flowchart LR
  subgraph OUT["Outside (played by test tools: Bruno, k6, a jPOS client)"]
    AQ["Acquirer and scheme"]
  end
  subgraph CZ["Card zone (PCI): its own Docker network and database"]
    SIM["card-processor-simulator<br/>ISO 8583 face (jPOS)<br/>JSON face (Pismo-style)"]
    VAULT["Token vault<br/>(OpenBao Transit encryption)"]
    SIM --- VAULT
  end
  subgraph BZ["Bank zone (Nostro): tokens only, never a PAN"]
    CS["card-service<br/>cards, controls, limits,<br/>authorizations, matching"]
    LS["ledger-service<br/>holds (FR-8), entries (FR-2)"]
    AS["account-service /<br/>customer-service"]
  end
  AQ -- "ISO 8583: 0100, 0400, 0800" --> SIM
  SIM -- "JSON: decision call + events (signed)" --> CS
  CS -- "place / capture / release holds" --> LS
  CS --> AS
```

| Part | What it does | Notes |
|---|---|---|
| **`card-service`** (new, bank zone) | Card records (token, last 4, expiry, status, product, account), freeze and unfreeze, controls (online, contactless, MCC, country), limits, the authorization decision, authorization records (processor ID ↔ hold ID), clearing and matching, refunds, the expiry job, the daily reconciliation | Its own service and database, like every Nostro service (decision of 2026-10-15). Runs in each market cell (E6). **Never sees a PAN, a CVV or a PIN.** |
| **`ledger-service`** (changed) | Two-phase holds (§7.1), the narrow overdraft exception (§7.2), the new bank accounts (§6.1) | Still knows nothing about cards. |
| **`card-processor-simulator`** (new, card zone) | Plays the external processor **and** the scheme, so Nostro runs offline and tests are repeatable. JSON face first (issue cards, "simulate authorization / clearing / refund / reversal / expiry", signed calls and events), ISO 8583 face later. | Like the `rail-simulator` planned for SEPA. Vendor sandboxes (Marqeta, Lithic, Stripe) offer the same "simulate" endpoints. **Test card numbers only.** |
| **`CardProcessor` port** (inside `card-service`) | The interface towards any processor. First adapter: our simulator's Pismo-style JSON contract. A real vendor would be a second adapter. | Same pattern as `ComplianceRules` (NST-40). |

### 8.1 The authorization flow inside Nostro

```mermaid
sequenceDiagram
    autonumber
    participant SIM as card-processor-simulator
    participant CS as card-service
    participant L as ledger-service
    SIM->>CS: POST decision (signed): card token, amount, MCC, auth ID
    CS->>CS: check signature, seen this auth ID before?
    CS->>CS: card status, controls, limits (own database)
    alt a check fails
        CS-->>SIM: decline (e.g. 57, 61, 62)
    else all checks pass
        CS->>L: place hold (Idempotency-Key = auth ID)
        alt enough money
            L-->>CS: 201 hold ID
            CS->>CS: save authorization (auth ID ↔ hold ID)
            CS-->>SIM: approve (00) + approval code
        else not enough money
            L-->>CS: 422 LDG2001
            CS-->>SIM: decline (51)
        end
    end
```

### 8.2 The clearing flow

```mermaid
sequenceDiagram
    autonumber
    participant SIM as card-processor-simulator
    participant CS as card-service
    participant L as ledger-service
    SIM->>CS: clearing event (signed, event ID)
    CS->>CS: inbox: event ID already done? then stop
    CS->>CS: match to an authorization (§3.5)
    alt matched
        CS->>L: capture hold (amount from the clearing)
    else not matched
        CS->>L: force post (allowed overdraft list, D2)
    end
    L-->>CS: entry posted
    CS->>CS: mark the authorization cleared
```

---

## 9. PCI design for Nostro

**Bank zone** (`card-service`, ledger and the rest):

- Stores only the card **token**, the last 4 digits, the expiry and the status (blueprint §8.5).
- Shows the full card number to the customer only through the processor's secure display (in our simulator: a separate endpoint in the card zone).
- Never receives a PAN, a CVV or a PIN. A test proves it: no field of the bank-side API accepts them.

**Card zone** (`card-processor-simulator`):

- Turns a PAN into a token at the **first** step; only the token goes further.
- Encrypts stored PANs with the **OpenBao Transit** engine (OpenBao is the open-source fork of HashiCorp Vault; our blueprint already uses it). The key never leaves OpenBao.
- Never stores DE35 (track data), DE52 (PIN block) or the CVV.
- Masks every PAN in logs: at most the BIN and the last four digits.
- Runs on its own Docker network with its own database; only the simulator reaches that database.
- Uses only official test card numbers (for example `4111111111111111`).

**Automatic checks:**

- A Jenkins step (NST-39) fails the build if any log file or database dump contains a number of 13 to 19 digits that passes the Luhn check.
- A test asserts that the bank zone's tables have no column that can hold a PAN.

**What this teaches:** segmentation, tokenization, encryption as a service, key separation, masking, and "prove it in CI": real PCI and DevOps skills at the same time.

---

## 10. Where ISO 8583 fits without breaking our design

A real processor speaks ISO 8583 towards the schemes and JSON towards the bank. Our simulator does the same:

- **JSON face** (first): calls `card-service` exactly as a Pismo-style processor would.
- **ISO 8583 face** (later): a jPOS server. A small jPOS client plays the acquirer and sends `0100`, `0400` and `0800`. The simulator turns each message into the same JSON calls.

So you learn real ISO 8583 (MTI, bitmap, data elements, response codes, repeats and reversals) and Nostro still "buys" its processing like a real neobank. **Hands-on exercises** for that stage:

1. Build a `0100`, send it, read the `0110`. Print the bitmap in hex and explain each bit.
2. Send the same `0100` twice: one hold only, the same answer.
3. Send a `0400` with DE90 pointing to the first message: the hold is released.
4. Keep the line alive with `0800` echo messages.
5. Write the GenericPackager XML for a small "Nostro dialect".

---

## 11. The plan: what we build, and when

### 11.1 Short codes used here

- **L1–L3:** ledger work that cards need.
- **C1–C7:** the stages of epic **E7 Cards**.

### 11.2 The stages

| Stage | What we build | Phase | Needs first | Test focus (testing path) |
|---|---|---|---|---|
| **Now** | Nothing for cards. **Read §1–§7.** The habits are already in Phase 1: idempotency (NST-12, NST-15), no personal data in logs (NST-7), reversal instead of delete (NST-18). | Phase 1 (E0–E5) | — | — |
| **L1** | **Two-phase holds** in the ledger: hold record, place, capture (partial, several, over), release, expire (§7.1). | Phase 2 | Phase 1 done (NST-21); decision D1 | Every hold state; parallel captures; expiry job |
| **L2** | **The narrow overdraft exception** written into the FRD (§7.2). Built together with C3. | Phase 2 | Decision D2 | Only listed business types may go below 0 |
| **L3** | **Events** (FR-10, outbox) and the **audit trail** (FR-13), already planned. | Phase 2 | Kafka (T33) | Duplicate events handled |
| **C1** | **Cards foundation:** `card-service` (card record, freeze, controls, limits, products), PCI rules **from day one** (§9 bank zone), simulator JSON face v1 (issue card, simulate authorization). | Phase 2 | L1, decisions D4, D5 | No PAN accepted anywhere; masking |
| **C2** | **Authorization → hold:** the decision flow (§8.1), decline codes, idempotency on the processor's authorization ID, reversal → release, the expiry job, decision time under load. | Phase 2 | C1 | Same auth twice; reversal for an unknown auth; k6 p95 of the decision |
| **C3** | **Clearing → capture:** matching, partial / several / over captures, force post with the overdraft exception, refunds, restricted card when negative. | Phase 2 | C2, L2 | Clearing before the auth event; double clearing; force post |
| **C4** | **The processor adapter, Pismo-style:** the `CardProcessor` port, signed webhooks (HMAC + timestamp), inbox table, out-of-order events, retries and dead letters, contract tests with the simulator. | Phase 2 | C3, L3 | Contract tests (Pact); unsigned call refused; replay refused |
| **C5** | **Settlement and reconciliation:** the daily settlement report, payable to the scheme, interchange income, scheme fees, three-way reconciliation (auth / clearing / settlement), suspense. | Phase 3 | C4; with FR-11 | Every difference lands in suspense with a reason |
| **C6** | **The ISO 8583 face** of the simulator with jPOS (§10). Can move earlier if you want ISO 8583 practice sooner. | Phase 3 (or any time after C2) | C2 | Repeats, reversals, echo; bitmap read by hand |
| **C7** | **PCI zone hardening:** own Docker network, OpenBao Transit, the Jenkins Luhn scan, access roles, an ADR on the card data scope. | Phase 3 (before anything leaves the laptop) | C1; Jenkins (NST-39) | The scan fails on a planted test PAN |
| **Later** | Another currency (FX, §7.6); chargebacks and disputes; 3-D Secure and strong customer authentication for online payments (PSD2), with contactless exemptions; cash at ATMs; credit cards (revolving credit, statement cycle, interest, minimum payment: Pismo's main field); phone wallets (Apple Pay, Google Pay) with network tokens; fraud scoring; card production and PINs. | Phase 4+ | C1–C7 | — |

**E6 (markets) and E7 (cards) can run side by side** after Phase 1. Cards are market-aware from the start, because `card-service` runs in each market cell like the ledger.

```mermaid
flowchart LR
  P1["Phase 1 done<br/>(NST-21)"] --> L1["L1 two-phase holds"]
  P1 --> L3["L3 events + audit"]
  D2["Decision D2"] --> L2["L2 overdraft exception"]
  L1 --> C1["C1 cards foundation"]
  C1 --> C2["C2 authorization → hold"]
  C2 --> C3["C3 clearing → capture"]
  L2 --> C3
  C3 --> C4["C4 processor adapter"]
  L3 --> C4
  C4 --> C5["C5 settlement + reconciliation"]
  C2 --> C6["C6 ISO 8583 face"]
  C1 --> C7["C7 PCI hardening"]
```

### 11.3 Which concept, when

| Concept | Learn | Build in |
|---|---|---|
| Parties, authorization, clearing, settlement | now (§1–§2) | C2, C3, C5 |
| Holds as two-phase transfers | now (§7.1) | L1 |
| Money we cannot refuse | now (§7.2) | L2 + C3 |
| Card-style idempotency | now (§7.3) | C2, C4 |
| ISO 8583 | now (§3) | C6 |
| PCI DSS rules | now (§4) | C1 (rules), C7 (hardening) |
| Processor integration patterns, Pismo | now (§5) | C4 |
| Interchange, scheme fees, settlement accounting | now (§6) | C5 |
| Matching and three-way reconciliation | now (§7.5) | C3, C5 |
| FX, disputes, 3-D Secure, credit cards | later | Phase 4+ |

---

## 12. Decisions to take before any ticket

| # | Decision | Options | Recommendation | Needed before |
|---|---|---|---|---|
| **D1** | How the ledger holds money | (a) only the two pots (today's FR-8); (b) the pots **plus** a record per hold; (c) only hold records, no HELD pot | **✅ Decided 2026-12-18 (Agshin): (b).** The pots keep the double-entry balances exact; the records ("a list of reservations, one line per card payment") track each authorization. | L1 |
| **D2** | Card money we cannot refuse vs BR-2.9 | (a) BR-2.9 stays strict, forced amounts go to a suspense account; (b) a negative balance only for a short list of forced business types, only from `card-service`, with an event and a restricted card | **✅ Decided 2026-12-18 (Agshin): (b).** The balance may go below 0 only in the "can't say no" cases; the card is blocked until the customer adds money. A normal authorization is still approved only if the money is there. (a) would hide the customer's debt in a bank account. | L2, C3 |
| **D3** | Order of the processor work | (a) the Pismo-style adapter first, ISO 8583 face later; (b) the reverse | **(a).** Nostro buys its processing (ADR-009), so the adapter is the real integration; ISO 8583 is learned in the simulator. | C4, C6 |
| **D4** | Where the card code lives | (a) its own `card-service` per market cell + a separate simulator in the card zone; (b) inside an existing service | **(a).** Matches "every part is its own service" (2026-10-15) and keeps the PCI zone separate. | C1 |
| **D5** | Scope of the first version | debit only, PLN only, purchases (in shop and online); no ATM, no FX, no disputes, no credit | **Yes.** Everything else is in "Later". | C1 |
| **D6** | Settings to fill when C2 and C3 start | hold expiry per MCC group (default 7 days, hotels and car rental 30); tip tolerance per MCC group (for disputes only); default limits per payment and per day | Dated rows in a table, like the market rules (NST-41), so a change is audited. | C2, C3 |

After the decisions: write the FRD changes (FR-8, BR-2.9), write the `card-service` FRD, then create epic E7 and its tickets in Jira.

---

## 13. Traps we noted

1. **Refusing a clearing record.** It cannot be refused, only disputed later (§7.2).
2. **Using the authorized amount as the final amount.** Clearing often differs (§2.2).
3. **Matching clearing to holds by amount only.** Two coffees of 12.00 on the same day break it (§3.5).
4. **Mixing numeric and letter currency codes** (`985` vs `PLN`) (§3.3).
5. **Logging request bodies** "for debugging" in the card zone: a PAN leak (§4.3).
6. **Storing the CVV "only for a moment".** Never, not even encrypted (§4.1).
7. **Placing a second hold for a repeated authorization** (§7.3).
8. **A hold that never expires.** The customer's money stays blocked (§2.4).
9. **Calculating interchange ourselves** instead of booking the scheme's numbers (§6.3).
10. **Calling another system while a row is locked** in the decision path (§7.4).
11. **Booking authorizations to a bank account** and creating the hottest account in the bank (§7.4).
12. **Time zones and cut-offs.** The scheme's business day is not our local day; the clearing date is not the authorization date.
13. **Zero-decimal and three-decimal currencies** (JPY, BHD) in 12-digit minor-unit amounts.
14. **Approving when the ledger times out.** Decline with `91`; never approve without a hold.
15. **jPOS is AGPL.** Fine for learning; a company must check the license.
16. **Hold lines in the statement.** Placing and releasing a hold are not payments; show them as "pending", not as statement lines (§7.7).

---

## 14. Skills this builds

| Industry skill | Where it comes from in this plan |
|---|---|
| Processor knowledge (Pismo: APIs, events, data model) | §5, C4, and reading Pismo's documentation with the §5.4 map |
| Fintech, banking, payments or insurance experience | Nostro as a whole; your QA work on insurance quotes, policies and partner integrations already counts |
| Card processing, ISO 8583 | §2–§3, C2, C3, C6 |
| PCI DSS and secure handling of card and personal data | §4, §9, C1 (rules), C7 (hardening) |
| Integrating core banking or card platforms | §5.5, C4, C5 |

---

## 15. Glossary

| Term | Meaning |
|---|---|
| **Acquirer** | The merchant's bank or payment provider |
| **Advice** | A message that tells about something already done (`0120`, `0420`); it must be accepted |
| **ARN** | Acquirer Reference Number; the key of a clearing record in disputes |
| **Authorization** | The real-time "may this card pay?" question and its answer |
| **Available balance** | What the customer can spend now (`AVAILABLE`) |
| **BIN / IIN** | The first 6–8 digits of the card number; they name the issuer |
| **Bitmap** | The bits that say which data elements a message has |
| **Book balance** | Available plus held money |
| **Capture** | Taking money from a hold when the clearing arrives |
| **CDE** | Cardholder data environment: every system that touches card data, plus the systems connected to them |
| **Chargeback** | The issuer claims money back for a disputed payment |
| **Clearing** | The later record with the final amount |
| **Data element (DE)** | One numbered field of an ISO 8583 message |
| **Dual message / single message** | Authorization and clearing as two messages, or as one (`0200`) |
| **Force post** | A clearing booked without a matching hold |
| **HSM** | Hardware Security Module; a device that keeps keys and does card cryptography |
| **Interchange** | The fee the issuer earns on each purchase; capped in the EU |
| **Issuer** | The cardholder's bank: Nostro |
| **Issuer processor** | The company that runs card systems for the issuer (Pismo, Marqeta, …) |
| **JIT funding / authorization webhook** | The processor's real-time question to the bank's core |
| **Luhn check** | The check-digit rule of card numbers |
| **MCC** | Merchant Category Code; 4 digits for the kind of shop |
| **MTI** | Message Type Indicator; the 4 digits that start an ISO 8583 message |
| **PAN** | Primary Account Number; the card number |
| **Pending transfer / two-phase transfer** | A transfer that first reserves money and later posts or voids it |
| **Representment** | The acquirer's answer to a chargeback |
| **Response code** | DE39; `00` approved, `51` not enough money, … |
| **Reversal** | Cancelling an authorization (`0400`) |
| **RRN** | Retrieval Reference Number (DE37) |
| **SAD** | Sensitive authentication data: track data, CVV, PIN; never stored after authorization |
| **Scheme** | The card network: Visa, Mastercard |
| **Scheme fees** | What the scheme charges the issuer |
| **SCA / 3-D Secure** | Strong customer authentication for online card payments (PSD2) |
| **Settlement** | The daily money movement between banks through the scheme |
| **STAN** | System Trace Audit Number (DE11) |
| **Stand-in (STIP)** | The scheme or processor decides for the issuer when the issuer is down |
| **Tokenization** | Replacing the PAN with a random value that is useless outside the vault |

---

## 16. References

- **ISO 8583:1987** (financial transaction card messages). The scheme dialects (Visa, Mastercard) are given to members only.
- **PCI DSS v4.0.1**, PCI Security Standards Council, document library: <https://www.pcisecuritystandards.org>
- **Interchange Fee Regulation**, Regulation (EU) 2015/751.
- **PSD2** and its rules on strong customer authentication, Delegated Regulation (EU) 2018/389 (for 3-D Secure and contactless limits, "Later").
- **TigerBeetle** documentation, "two-phase transfers" (pending, post, void, timeout).
- **jPOS**: <https://jpos.org>, and the free *jPOS Programmer's Guide*.
- **OpenBao** (Transit secrets engine): <https://openbao.org>
- **Processor documentation** (the same patterns, different names): Pismo's developer documentation, Marqeta (JIT Funding), Lithic (Auth Stream Access), Stripe Issuing (authorization requests).
