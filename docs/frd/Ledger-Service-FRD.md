	# Ledger Service — Functional Requirements (FRD)

|              |                                                                     |
| ------------ | ------------------------------------------------------------------- |
| **Service**  | `ledger-service`                                                    |
| **Owner**    | Agshin                                                              |
| **Author**   | Claude (architect)                                                  |
| **Version**  | 2.3, 2026-12-18 (history in §14)                                    |
| **Status**   | Phase 1 ready for design                                            |
| **Based on** | Blueprint §5.3, §5.4, §6 (ledger), §13 (regulation) and T01 (double-entry accounting) |

> [!info] This document says **WHAT** the service must do and **WHY**, not **HOW** to code it.
> Classes, tables and code are the developer's design. If a sentence here sounds like a design decision, it's a business rule that any design must respect.

---

## Table of contents

> Click an entry to jump to that section.

- [[#0. How to read this document|0. How to read this document]]
    - [[#0.1 Who reads what|0.1 Who reads what]]
    - [[#0.2 Conventions|0.2 Conventions]]
- [[#1. Business context|1. Business context]]
    - [[#1.1 What a ledger is|1.1 What a ledger is]]
    - [[#1.2 Business goals|1.2 Business goals]]
    - [[#1.3 What goes wrong in banks without these rules|1.3 What goes wrong in banks without these rules]]
    - [[#1.4 The golden rule|1.4 The golden rule]]
    - [[#1.5 Markets one bank, several countries|1.5 Markets: one bank, several countries]]
- [[#2. Banking basics you need (explained from zero)|2. Banking basics you need (explained from zero)]]
    - [[#2.1 Customer money is the bank's debt|2.1 Customer money is the bank's debt]]
    - [[#2.2 The five account types|2.2 The five account types]]
    - [[#2.3 Double entry every movement has two sides|2.3 Double entry: every movement has two sides]]
    - [[#2.4 Debit and credit sides, not plus and minus|2.4 Debit and credit: sides, not plus and minus]]
    - [[#2.5 How a balance is calculated|2.5 How a balance is calculated]]
    - [[#2.6 Journal entry and posting|2.6 Journal entry and posting]]
    - [[#2.7 Ledger account vs bank account|2.7 Ledger account vs bank account]]
    - [[#2.8 Money as whole numbers (minor units)|2.8 Money as whole numbers (minor units)]]
    - [[#2.9 Idempotency the same request twice must move money once|2.9 Idempotency: the same request twice must move money once]]
    - [[#2.10 Concurrency two requests at the same second|2.10 Concurrency: two requests at the same second]]
    - [[#2.11 Write in pen immutability and reversal|2.11 Write in pen: immutability and reversal]]
    - [[#2.12 Glossary (quick reference)|2.12 Glossary (quick reference)]]
- [[#3. Who uses the ledger (actors)|3. Who uses the ledger (actors)]]
- [[#4. Architecture diagrams|4. Architecture diagrams]]
    - [[#4.1 Where the ledger sits (context)|4.1 Where the ledger sits (context)]]
    - [[#4.2 What happens when an entry is posted (FR-2)|4.2 What happens when an entry is posted (FR-2)]]
    - [[#4.3 The life of held money (FR-8, Phase 2)|4.3 The life of held money (FR-8, Phase 2)]]
    - [[#4.4 Markets and cells (Phase 3)|4.4 Markets and cells (Phase 3)]]
- [[#5. Business scenarios|5. Business scenarios]]
    - [[#5.1 Chart of accounts used in the scenarios|5.1 Chart of accounts used in the scenarios]]
    - [[#Example 1 customer A deposits 100.00 PLN|Example 1: customer A deposits 100.00 PLN]]
    - [[#Example 2 A sends 30.00 PLN to B, plus a 1.00 PLN fee|Example 2: A sends 30.00 PLN to B, plus a 1.00 PLN fee]]
    - [[#Example 3 A tries to send 80.00 PLN to B|Example 3: A tries to send 80.00 PLN to B]]
    - [[#Balances after examples 1–3|Balances after examples 1–3]]
    - [[#Example 4 a retry after a lost answer (what-if)|Example 4: a retry after a lost answer (what-if)]]
    - [[#Example 5 two payments at the same second (what-if)|Example 5: two payments at the same second (what-if)]]
    - [[#Example 6 a wrong deposit is reversed|Example 6: a wrong deposit is reversed]]
    - [[#Example 7 a transfer between two markets (what-if, Phase 3)|Example 7: a transfer between two markets (what-if, Phase 3)]]
- [[#6. Functional requirements|6. Functional requirements]]
    - [[#FR-1. Create a ledger account · Phase 1|FR-1. Create a ledger account · Phase 1]]
    - [[#FR-2. Post a journal entry · Phase 1 · ⭐ the heart of the service|FR-2. Post a journal entry · Phase 1 · ⭐ the heart of the service]]
    - [[#FR-3. Entries are immutable · Phase 1|FR-3. Entries are immutable · Phase 1]]
    - [[#FR-4. Reverse an entry · Phase 1|FR-4. Reverse an entry · Phase 1]]
    - [[#FR-5. Get an account's balance · Phase 1|FR-5. Get an account's balance · Phase 1]]
    - [[#FR-6. List an account's postings (statement) · Phase 1|FR-6. List an account's postings (statement) · Phase 1]]
    - [[#FR-7. Get one entry · Phase 1|FR-7. Get one entry · Phase 1]]
    - [[#FR-8. Holds reserve money for a pending payment · Phase 2|FR-8. Holds: reserve money for a pending payment · Phase 2]]
    - [[#FR-9. Nightly self-check · Phase 2|FR-9. Nightly self-check · Phase 2]]
    - [[#FR-10. Publish events · Phase 2 (needs Kafka, T33)|FR-10. Publish events · Phase 2 (needs Kafka, T33)]]
    - [[#FR-11. Reconciliation with the sponsor bank · Phase 3|FR-11. Reconciliation with the sponsor bank · Phase 3]]
    - [[#FR-12. One ledger per market (cells) · Phase 3|FR-12. One ledger per market (cells) · Phase 3]]
    - [[#FR-13. Audit trail · Phase 2|FR-13. Audit trail · Phase 2]]
- [[#7. Requirements at a glance|7. Requirements at a glance]]
- [[#8. API (contract level)|8. API (contract level)]]
    - [[#8.1 Operations|8.1 Operations]]
    - [[#8.2 Rules for every endpoint|8.2 Rules for every endpoint]]
    - [[#8.3 Error codes|8.3 Error codes]]
    - [[#8.4 The endpoints, one by one|8.4 The endpoints, one by one]]
        - [[#8.4.1 Create an account|8.4.1 Create an account]]
        - [[#8.4.2 Get an account and its balance|8.4.2 Get an account and its balance]]
        - [[#8.4.3 Account statement|8.4.3 Account statement]]
        - [[#8.4.4 Post an entry|8.4.4 Post an entry]]
        - [[#8.4.5 Get an entry|8.4.5 Get an entry]]
        - [[#8.4.6 Reverse an entry|8.4.6 Reverse an entry]]
        - [[#8.4.7 What the API does not offer, on purpose|8.4.7 What the API does not offer, on purpose]]
    - [[#8.5 How the API changes over time|8.5 How the API changes over time]]
- [[#9. Non-functional requirements|9. Non-functional requirements]]
    - [[#9.1 The list|9.1 The list]]
    - [[#9.2 Size and speed|9.2 Size and speed]]
- [[#10. Scope, assumptions and open points|10. Scope, assumptions and open points]]
    - [[#10.1 Out of scope (for now)|10.1 Out of scope (for now)]]
    - [[#10.2 Assumptions|10.2 Assumptions]]
    - [[#10.3 Open points (to decide later)|10.3 Open points (to decide later)]]
    - [[#10.4 Future change requests (parked)|10.4 Future change requests (parked)]]
- [[#11. Acceptance criteria for Phase 1 (definition of done)|11. Acceptance criteria for Phase 1 (definition of done)]]
- [[#12. Questions to think about before coding|12. Questions to think about before coding]]
- [[#13. Where to start development (your roadmap)|13. Where to start development (your roadmap)]]
- [[#14. Change history|14. Change history]]

---

## 0. How to read this document

### 0.1 Who reads what

| You are… | Read first | Then |
|---|---|---|
| **Developer** | §1 Business context, §2 Banking basics | §6 requirements (rules + acceptance criteria), §8 API, §9 non-functional, §12 design questions |
| **Tester / QA** | §2 Banking basics, §5 Scenarios | The **acceptance criteria (AC)** under each FR in §6, §8.3 error codes, §11 Phase 1 done |
| **Business, support, operations** | §1, §2.1–§2.6, §5 | §3 who uses the ledger, §10 out of scope |

**New to banking?** Read §2 from top to bottom once. Every later section uses only the words explained there, and the glossary (§2.12) is there when you forget one.

### 0.2 Conventions

| Mark | Meaning |
|---|---|
| **FR-n** | A functional requirement: something the service must do. |
| **BR-n.m** | A business rule inside FR-n. Each one is testable. |
| **AC-n.m** | An acceptance criterion for FR-n, written as *Given / When / Then*. A tester can turn each one into a test case. |
| **Must / must not** | Not optional. Breaking it is a defect. |
| **Phase 1 / 2 / 3** | When it's built. Phase 1 = the first working version (MVP). |
| `CODE` | A value exactly as the system uses it (account code, error code, business type). Error codes look like `LDG2001`; the name behind each number is in §8.3. |
| Amounts | In examples, PLN. Inside the system, amounts are whole numbers in **grosze** (1 PLN = 100 grosze), so `3000` = 30.00 PLN. See §2.8. Examples between two markets (Example 7) use EUR. |

| Box | Meaning |
|---|---|
| 💡 **In plain words** | The same thing without jargon, often with a small story. |
| ⚠️ **Trap** | A mistake people often make here. |
| 🧠 **Your exercise** | A question for the owner to answer before reading on. The answer is deliberately not in this document. |

---

## 1. Business context

### 1.1 What a ledger is

A **ledger** is the bank's book of money. It records, for every "pot" of money in the bank, **how much is in it** and **every movement in and out of it**, with the date, the reason and who asked for it.

In Nostro, `ledger-service` is that book. It's the **single source of truth for money**: if the ledger says a customer has 100.00 PLN, they have 100.00 PLN. The mobile app, the statement, a support agent and an auditor all get that number from the ledger.

The ledger knows only three things: **accounts** (the pots), **entries** (the movements) and **balances** (how much is in each pot). It doesn't know customer names, IBANs, cards or SEPA. Other services know those, and they tell the ledger only "move this much money from this pot to that pot, for this reason".

Nostro is built to work in **several countries** (§1.5). The ledger is the same in every one of them. It does not know which country it serves, and no country rule is written into it.

> [!tip] 💡 In plain words
> Imagine a very strict accountant with a notebook. Anyone in the bank may ask: *"move 30 zł from Agshin's pot to Leyla's pot, it's transfer #777"*. The accountant checks the request, writes it down in pen, and updates both pots. The accountant never forgets, never erases, and never writes the same request down twice.

### 1.2 Business goals

| ID | Goal | What it means for the business |
|---|---|---|
| G1 | **Balances are always right** | A customer never sees money they don't have, and never loses money they do have. A wrong balance is the worst kind of bank incident. |
| G2 | **Full history, forever** | Auditors and the regulator can see every movement ever made: when, why, by whom. Nothing is changed or deleted afterwards. |
| G3 | **No double payments** | When a network problem makes a caller send the same request twice, money moves once. |
| G4 | **One truth for everyone** | Every service that needs a balance asks the ledger. No service keeps its own copy. |
| G5 | **Money is never created or lost** | Every movement takes money from somewhere and puts the same amount somewhere else. The books always add up. |
| G6 | **One bank, many markets** | The same ledger code and the same rules serve every country. Opening a new market means new configuration and a new cell, not a rewrite (§1.5). |
| G7 | **Data stays in its market** | The ledger data of a market lives in that market's own database, so a regulator's residency rule can be met (FR-12). |
| G8 | **Fast at full size** | The app feels instant for a million customers on salary day, in year 3 as on day 1. Speed is never bought with correctness (NFR-1, §9.2). |

### 1.3 What goes wrong in banks without these rules

These are real kinds of incidents. The requirements in §6 exist to prevent each one.

| Incident | What the customer sees | Prevented by |
|---|---|---|
| A payment is sent, the answer times out, the caller retries, the bank pays twice | "I paid my rent twice!" | Idempotency (§2.9, FR-2) |
| Two payments from the same account at the same second both pass the "enough money?" check | The account goes below zero; the bank lost money | Concurrency rule (§2.10, FR-2) |
| A developer "fixes" a wrong amount directly in the database | The audit finds history was rewritten: a serious regulatory finding | Immutability (FR-3), reversals (FR-4) |
| The app shows one balance and the statement adds up to another | The customer stops trusting the bank | One stored balance, checked against the history (FR-5, FR-9) |
| Money was taken from one account but never arrived in the other | Money "disappeared" | All-or-nothing saving (FR-2) |
| Amounts like 0.1 + 0.2 become 0.30000000000000004 | Off-by-a-grosz balances that never reconcile | Whole-number amounts (§2.8, NFR-2) |
| A country rule is copied into the core code with an `if` | Every new country means changing money code, and a fix for one country breaks another | One code for all markets; rules are data or one strategy per market (§1.5, NFR-10) |
| A customer's data is stored in a country where the law forbids it | A fine, and a stop order from the regulator | One cell and one database per market (FR-12, NFR-9) |
| Everything is fast in testing with 100 rows. After a year there are a billion postings, and the statement reads the whole table | "My history takes 10 seconds to load", then the app times out | One planned index for every query, cursor paging, proof on realistic data (§9.2) |
| Every payment also books a fee on the same bank account, so every payment waits for the lock on that one row | Payments slow down or time out at the busiest hour | Hot accounts are measured and split when needed (§9.2.5) |

### 1.4 The golden rule

> **Money is never created or destroyed inside the ledger. It only moves between accounts.**

Even a deposit from outside is a movement: from the bank's account at its partner bank (the *settlement account*) to the customer's account. §2 explains why.

> [!question] 🧠 Your exercise (from Part 1)
> G4 says `account-service` must not keep its own copy of the balance. **Why not?** What would go wrong on a busy day if it did?

> [!success]- Answer (click to open)
> **Two copies of one number always drift apart sooner or later.** The ledger and `account-service` have separate databases, so no single transaction can update both. Every payment would need two saves in two places, and the second one can fail.
>
> **A busy day (salary day), step by step:**
> 1. Agshin has 100.00. His salary of 5,000.00 arrives. The ledger saves it: **5,100.00**.
> 2. `account-service` must now update its copy, but it's overloaded and the call times out. Its copy still says **100.00**.
> 3. Agshin opens the app and sees 100.00. "Where is my salary?" He calls support, and support sees two different numbers. Which one is true?
> 4. The opposite is worse. Agshin spends 80.00, the ledger saves **20.00**, but the copy update fails and still shows 100.00. If anything decides "enough money?" from the copy, Agshin can spend money he no longer has, and the bank loses it.
>
> **What goes wrong, in short:**
> - **Wrong balance shown:** customers lose trust, and support gets flooded with calls.
> - **Wrong decisions:** an overdraft check on a stale copy lets money be spent twice.
> - **No clear truth:** in a dispute or an audit, nobody knows which number counts.
> - **Extra work forever:** retries, repair jobs and reconciliation between the two copies, just to fix a problem that didn't need to exist.
>
> **So:** the ledger is the only place the balance lives (G4). `account-service` **asks** the ledger every time it needs the number. If that's ever too slow, the fix is a short-lived cache with a clear "as of" time, never a second source of truth.

### 1.5 Markets: one bank, several countries

Nostro is designed to work in more than one country. A **market** is one country or region where Nostro has customers, for example `PL` or `DE`. Each market has its own law, its own regulator, its own limits, its own supported currencies and its own rule about **where data may be stored**.

**Who does what**

| Part | Job | Knows the market? |
|---|---|---|
| `ledger-service` | Money: accounts, entries, balances | **No.** The same code and the same rules in every market. |
| `customer-service`, `account-service` | Customers and bank accounts | Yes. The customer's **home market** is set at sign-up. |
| `payment-service` | The payment flow | Yes. It asks compliance before it posts to the ledger. |
| `compliance-service` (later) | Market rules: limits, KYC levels, extra checks. One per cell, because it reads customer data. | Yes, from its market profile. This is **the one place** where country logic lives. |
| `kyc-service` (later) | Identity checks through a vendor | Yes. |
| `reporting-service` (later) | Reports for each regulator, built from events | Yes. One adapter per regulator. |
| Gateway and market directory (later) | The directory knows only *customer id → home market* (no name, no address). The gateway uses it to send each request to the right cell. | Yes. It reads the directory. The client never chooses the market in a request. |

**Three design rules**

1. **The core knows no country.** There is no `if (market == "DE")` in the ledger or in any core code. A difference between markets is either **data** (a limit, a currency list, a retention time) or **one strategy class per market** in the compliance side, when the logic itself differs.
2. **One cell per market.** A **cell** is a full copy of the services with its own database and its own event topics. The code is the same. Only the market profile (configuration) differs. The data of a market stays in its cell (FR-12, NFR-9).
3. **No transaction across cells.** A transfer between two markets is two normal entries, one in each cell, linked by the business reference (FR-12, Example 7).

> [!tip] 💡 In plain words
> Think of a bank with a branch in each country. The accounting rules are the same in every branch. Each branch has its own safe, and a local compliance officer who knows the local law. The head office never carries the money in one bag from one safe to another. Each side writes its own entry.

> [!warning] ⚠️ Trap: market is not currency
> One market can support several currencies, and one currency (EUR) is used in many markets. The list of currencies is a property of the **market profile** (BR-1.4), not of the country name.

**When:** Phase 1 runs **one cell** only, on your computer. The market-aware parts come after Phase 1 (epic E6). The reasons and the options we rejected are in `docs/discussions/2026-12-13-multi-market-design.md`.

---

## 2. Banking basics you need (explained from zero)

### 2.1 Customer money is the bank's debt

When you put 100 zł into a bank, the money stops being "yours in your pocket". The bank now **holds** 100 zł and **owes** you 100 zł. Two things changed in the bank's books:

| What the bank has (assets) | What the bank owes (liabilities) |
|---|---|
| +100 zł in its account at the partner bank | +100 zł owed to you |

That's why, in the ledger, a **customer's account is a liability**: it's money the bank owes the customer. This surprises most people, and everything else follows from it.

### 2.2 The five account types

Every ledger account has one **type**. The type says what kind of money it holds.

| Type | Meaning | Example in Nostro | Account code example |
|---|---|---|---|
| `ASSET` | What the bank **has** | Nostro's money at the sponsor (partner) bank | `BANK:SETTLEMENT:PLN` |
| `LIABILITY` | What the bank **owes** | A customer's money | `CUST:123:AVAILABLE` |
| `EQUITY` | What the bank's **owners** put in | The founders' starting capital | `BANK:EQUITY:CAPITAL:PLN` |
| `INCOME` | What the bank **earns** | Transfer fees charged to customers | `BANK:INCOME:FEES:PLN` |
| `EXPENSE` | What the bank **spends** | Fees Nostro pays to the payment network | `BANK:EXPENSE:SCHEME_FEES:PLN` |

They always fit this equation, which is a free correctness check:

> **Assets = Liabilities + Equity + (Income − Expenses)**

### 2.3 Double entry: every movement has two sides

Because money only moves (§1.4), each movement is written **at least twice**: once where it leaves, once where it arrives. That's **double-entry bookkeeping**, used by every bank and company since the 15th century. If the two sides don't match, there's a mistake, and the ledger refuses to save it.

### 2.4 Debit and credit: sides, not plus and minus

Each line of a movement is on one of two **sides**:

- **Debit (D)**, the left column
- **Credit (C)**, the right column

Whether a side makes an account **bigger or smaller** depends on the account's type:

| Account type | Debit (D) makes it… | Credit (C) makes it… | Normal side* |
| ------------ | ------------------- | -------------------- | ------------ |
| `ASSET`      | bigger ⬆            | smaller ⬇            | Debit        |
| `EXPENSE`    | bigger ⬆            | smaller ⬇            | Debit        |
| `LIABILITY`  | smaller ⬇           | bigger ⬆             | Credit       |
| `EQUITY`     | smaller ⬇           | bigger ⬆             | Credit       |
| `INCOME`     | smaller ⬇           | bigger ⬆             | Credit       |

\* The **normal side** is the side that makes the account bigger. The ledger works it out from the type; nobody sends it.

> [!tip] 💡 In plain words: why some accounts grow with D and others with C
> Forget the five names for a moment. **D is the left column, C is the right column**, and the bank's book has two sides:
>
> ```
>         LEFT (D)                    RIGHT (C)
>   What the bank HAS          Whose money it IS
>   ────────────────           ─────────────────
>   100 zł at the              100 zł belongs to
>   partner bank               customer A
> ```
>
> When customer A deposits 100 zł, **both sides grow by 100 at the same time**:
> - The bank **has** 100 more → left side → grows with **D**. That's an **asset**.
> - That 100 **belongs to** customer A → right side → grows with **C**. That's a **liability**.
>
> So every account grows on the side where it lives:
>
> | Lives on | Account types | Grows with (normal side) |
> |---|---|---|
> | **Left:** what the bank has | `ASSET` | D |
> | **Right:** whose money it is | `LIABILITY` (customers), `EQUITY` (owners), `INCOME` (what the bank earned) | C |
>
> **`EXPENSE` is the odd one:** it's money the bank spent, the opposite of income. Income grows on the right, so expense grows on the left, with **D**.

**The one fact to remember (T01):** for a customer account (a liability), **credit = money in, debit = money out**.

> [!warning] ⚠️ Trap: "debit" and "credit" in everyday language
> "Credit" in "credit card" or "loan" means borrowing. That's a different meaning. In the ledger, debit and credit are only the **two columns**. Your bank statement saying *"debit 30 zł"* when you pay is the same idea seen from the bank's book: your account (a liability) was debited, so it got smaller.

### 2.5 How a balance is calculated

> **Balance = total on the normal side − total on the other side**

**What this sentence means, word by word:**

- **Normal side** = the column that makes this account **bigger** (§2.4). Every account type has exactly one:
  - `ASSET`, `EXPENSE` → normal side is **D**
  - `LIABILITY`, `EQUITY`, `INCOME` → normal side is **C**
- **Total on the normal side** = add up every amount ever written in that column. That's all the money that came **in**.
- **Total on the other side** = add up every amount in the opposite column. That's all the money that went **out**.
- **Balance** = money in − money out.

So the one formula becomes two concrete ones, depending on the type:

| Account type | Normal side | Other side | Balance = |
|---|---|---|---|
| `LIABILITY`, `EQUITY`, `INCOME` | C | D | **all C − all D** |
| `ASSET`, `EXPENSE` | D | C | **all D − all C** |

*Why it works this way:* for a customer account, C means money in, so C must be the plus part. For the bank's settlement account, D means money in, so D is the plus part. Same idea, mirrored.

- Customer account (liability, normal side credit): **balance = credits − debits**
- Settlement account (asset, normal side debit): **balance = debits − credits**

*Example:* Agshin's account got credits of 100.00 and 20.00, and a debit of 30.00. Balance = (100 + 20) − 30 = **90.00 PLN**.

> [!tip] 💡 In plain words: two columns, one subtraction
> Think of each account as a pot with two columns, **D** and **C**. Add up each column, then subtract one total from the other. **Which** total you subtract from depends on the account type.
>
> **Customer account** (liability: money the bank owes): **balance = all C − all D.** C is money in, D is money out.
>
> Customer A from §5:
>
> | Entry | D | C |
> |---|---|---|
> | Example 1: deposit | | 100.00 |
> | Example 2: transfer + fee | 31.00 | |
> | **Total** | **31.00** | **100.00** |
>
> Balance = 100.00 − 31.00 = **69.00**
>
> **Bank's settlement account** (asset: money the bank has): the other way round, **balance = all D − all C.** After example 1: D 100.00, C 0 → **100.00**.
>
> **The service doesn't add up all lines every time** someone asks. It keeps the **current balance stored** on the account and updates that number in the same save as each new entry (FR-2, FR-5). The nightly check (FR-9) proves the stored number still equals the sum of all lines.

A **negative** balance on a customer account would mean the customer owes the bank (an overdraft). Nostro doesn't offer overdrafts, so customer accounts may never go below 0 (FR-2, BR-2.9). The one exception, from Phase 2, is a card payment the bank can't refuse (BR-8.9): the customer then owes the money, and the card is blocked until it is paid back. That is a debt to collect, not an overdraft product.

### 2.6 Journal entry and posting

- A **journal entry** (short: **entry**) is one business event, e.g. *"Agshin pays Leyla 30 PLN"*. It has a type, a reference and a date.
- A **posting** is one **line** of an entry: *this account, this side, this amount*.

An entry is like a **receipt**, and postings are the **lines on the receipt**. One entry always has 2 or more postings, and its debits equal its credits.

*Example:* entry "Agshin pays Leyla 30 PLN"

| Posting | Account | D | C |
|---|---|---|---|
| 1 | Agshin `CUST:123:AVAILABLE` | 3000 | |
| 2 | Leyla `CUST:456:AVAILABLE` | | 3000 |
| | **Total** | **3000** | **3000** ✅ |

Agshin's account (liability) is debited → smaller. Leyla's is credited → bigger. Nothing was created or lost.

### 2.7 Ledger account vs bank account

These are **not** the same thing, and mixing them up causes confusion everywhere.

| | Bank account | Ledger account |
|---|---|---|
| Lives in | `account-service` | `ledger-service` |
| Who sees it | The customer: it has an IBAN, an owner and a name like "Main account" | Only the bank's systems |
| Knows | Who owns it, its IBAN, whether it's open or blocked | Type, currency, balance, history |
| How many | One per product the customer opens | One or more **per bank account**, plus the bank's own internal accounts |

```mermaid
flowchart LR
    subgraph AS [account-service: what the customer sees]
        BA["Bank account 123<br/>owner: Agshin<br/>IBAN PL61 1090 ...<br/>currency PLN"]
    end
    subgraph LS [ledger-service: the money behind it]
        L1["CUST:123:AVAILABLE<br/>LIABILITY · PLN<br/>money he can spend"]
        L2["CUST:123:HELD<br/>LIABILITY · PLN<br/>money blocked for a pending payment"]
        BANK["BANK:SETTLEMENT:PLN<br/>ASSET · PLN<br/>the bank's own account"]
    end
    BA -- "has (Phase 1)" --> L1
    BA -. "has (Phase 2)" .-> L2
```

The `BANK:...` accounts belong to Nostro itself and have no bank account in `account-service`.

### 2.8 Money as whole numbers (minor units)

Computers store decimal fractions like 0.1 inexactly when they use floating point. In a bank, one wrong grosz is a defect. So:

- **Inside** the ledger, every amount is a whole number of the currency's **minor unit**: 12.34 PLN = `1234` grosze.
- **On the API**, amounts travel as a **string** with the exact number of decimals: `"12.34"`, never the JSON number `12.34`.
- Each currency has its own number of decimals (ISO 4217): PLN and EUR have 2, JPY has 0, BHD has 3. `"12.345"` PLN is invalid.
- A market supports only a **short list** of currencies (BR-1.4). Some ISO codes are not money for a bank account (for example `XXX`, `XAU`) and some have no decimals defined. They are refused.

### 2.9 Idempotency: the same request twice must move money once

**The problem:** `payment-service` asks the ledger to post a transfer. The ledger saves it, but the answer gets lost on the network. `payment-service` doesn't know whether it worked, so it **retries**. Without protection, the customer pays twice.

**The solution:** every write request carries an **idempotency key**, a unique ID chosen by the caller, like a ticket number (e.g. `pay-777`). The ledger remembers each key it has processed:

| The ledger receives… | It answers… | Money moves? |
|---|---|---|
| A new key | Processes the request normally | Yes, once |
| A key it has seen, **same** request | The **original** answer again | No |
| A key it has seen, **different** request | An error (`LDG1004`): the caller has a bug | No |

### 2.10 Concurrency: two requests at the same second

Agshin has 50 PLN. He taps "send 40" on his phone and on his laptop at the **same second**. Both requests read "balance 50, that's enough", and both pay. Now he has −30, and the bank lost 30.

This is called a **race condition** or **lost update**. The ledger must make the second request **wait** until the first is finished, so it sees 10 and is refused. How to do that is the hardest design question of the service (§12, question 2).

### 2.11 Write in pen: immutability and reversal

A saved entry is **never changed or deleted**. A mistake is corrected by adding a **new** entry that is its mirror image (a **reversal**): the same lines with debit and credit swapped. Both entries stay in the book, and their effects cancel out. That's exactly what a shop does with a refund: it doesn't delete the charge, it adds a refund line. FR-3 and FR-4 cover this.

### 2.12 Glossary (quick reference)

| Term | Plain meaning | Example |
|---|---|---|
| **Account code** | The unique, human-readable name of a ledger account | `CUST:123:AVAILABLE` |
| **Account type** | What kind of money an account holds (§2.2) | `LIABILITY` |
| **Allow negative** | Whether the account may go below 0. Customer accounts: never. | `false` |
| **Audit trail** | The record of who did what and when, kept forever | "entry #42 created by payment-service at 10:15 UTC" |
| **Balance** | How much is in an account now (§2.5) | 69.00 PLN |
| **Balanced entry** | Debits = credits, for each currency, inside one entry | 3100 D = 3100 C |
| **Book balance** | All of a customer's money: what they can spend plus what is held (FR-8, Phase 2) | 56.00 + 0.00 |
| **Business reference** | The ID of the business event in the calling service, to find it later | transfer ID `TRF-2026-000777` |
| **Business type** | What kind of event the entry is | `TRANSFER_INTERNAL` |
| **camt.053** | The standard daily bank-statement file a partner bank sends (Phase 3) | — |
| **Capture** | Taking the money of a hold when the payment is done; all at once or in parts (FR-8, Phase 2) | the café sends 44.00 |
| **Cell** | A full copy of Nostro's services with its own database, for one market (§1.5, FR-12) | cell `PL`, cell `DE` |
| **Chart of accounts** | The list of all ledger accounts and their types | §5.1 |
| **Commit / rollback** | Make all changes of a database transaction final / throw them all away | — |
| **Credit (C)** | The right-hand side of a posting (§2.4) | — |
| **Cursor pagination** | Loading a long list in pages by saying "give me the items after *this one*", so new items don't shift pages | FR-6 |
| **Data residency** | The rule that a market's data must be stored inside a given country or region | EU data in the EU |
| **Debit (D)** | The left-hand side of a posting (§2.4) | — |
| **Effective date** | The business day an entry counts for | 2026-10-19 |
| **Force post** | A card payment the bank must book without asking first, even if the money is not enough (BR-8.9, Phase 2) | an offline purchase on a plane |
| **Hash chain** | Each audit record holds the hash of the one before it, so a changed record breaks the chain and shows (FR-13) | — |
| **Hold** | Money put aside for a pending payment: not spendable, not gone yet. The ledger keeps one record per hold (FR-8, Phase 2) | a café card payment before the shop sends the final amount |
| **Home market** | The market of the customer's contract. It decides the rules and the cell. It is set at sign-up, never sent by the client. | `PL` |
| **Hot account** | An account that almost every entry touches, so every entry waits for its lock (§9.2.5) | `BANK:INCOME:FEES:PLN` |
| **Idempotency key** | The caller's ticket number that stops double processing (§2.9) | `pay-777` |
| **Index** | A sorted list the database keeps next to a table, like the index at the back of a book, so it can jump to rows instead of reading them all (§9.2.3) | index on `account.code` |
| **Inter-cell account** | A bank account in one cell that records the position against another market | `BANK:INTERCELL:FR:EUR` |
| **Journal entry** | One business event in the ledger, with 2+ postings (§2.6) | "A pays B 30 PLN" |
| **Ledger account** | One pot of money in the ledger (§2.7) | `BANK:INCOME:FEES:PLN` |
| **Market** | One country or region where Nostro has customers, with its own law and rules (§1.5) | `PL`, `DE` |
| **Market profile** | The configuration of one cell: market code, supported currencies, retention time (FR-12) | `application-pl.yml` |
| **Minor units** | The amount in the currency's smallest unit (§2.8) | 12.34 PLN = `1234` |
| **Normal side** | The side that makes an account bigger (§2.4) | credit, for liabilities |
| **Outbox** | A way to save "an event to publish" in the same transaction as the data (Phase 2) | FR-10 |
| **Overdraft** | A customer account going below 0. Not allowed in Nostro. | — |
| **p95 / p99** | A speed target: 95 (or 99) of every 100 requests must be faster than this | p95 ≤ 50 ms |
| **Partition** | One table stored in pieces, for example one piece per month, so a query reads only the pieces it needs (§9.2.6) | `posting` for 2027-01 |
| **Posting** | One line of an entry: account, side, amount (§2.6) | "D `CUST:123:AVAILABLE` 3000" |
| **Standard error** | The one JSON error shape used by every Nostro service: `traceId`, `timestamp` and an `error` object | §8.3 |
| **Query plan** | How the database will find the rows: with an index or by reading the whole table. `EXPLAIN ANALYZE` shows it with real times (§9.2.4) | "Index Scan" vs "Seq Scan" |
| **Read replica** | A read-only copy of the database, a moment behind the original, for heavy reads that must not slow down payments (§9.2.6) | FR-9 runs there |
| **Reconciliation** | Comparing our books with the partner bank's statement, line by line (Phase 3) | FR-11 |
| **Retention** | How long a record must be kept. It differs by market. | 5 years (AML) |
| **Reversal** | A new entry that cancels an older one by swapping D and C (§2.11) | FR-4 |
| **Running balance** | The balance right after a given posting, shown on a statement | "balance after: 69.00" |
| **Settlement account** | Nostro's own money at the sponsor bank; real money enters and leaves through it | `BANK:SETTLEMENT:PLN` |
| **Sponsor bank** | The licensed partner bank that connects Nostro to SEPA | — |
| **Suspense account** | A parking account for money we can't match yet (Phase 3) | `BANK:SUSPENSE:PLN` |
| **Transaction (database)** | A group of database changes that are saved all together or not at all | FR-2, BR-2.10 |

---

## 3. Who uses the ledger (actors)

| Caller | What it does with the ledger | Phase |
|---|---|---|
| `account-service` | Creates ledger accounts when a customer opens a bank account; reads balances and statements for the app | 1 |
| `payment-service` | Posts entries for deposits, transfers and fees; reverses wrong entries; later holds and releases money | 1 (holds: 2) |
| `card-service` | Places, captures and releases holds for card payments; the only caller allowed to send the "can't refuse" card entries (BR-8.9) | 2 |
| Back-office staff (through a back-office app) | Look up entries; post manual corrections with a second person's approval | Later |
| The ledger's own nightly job | Checks that the books add up (FR-9) | 2 |
| Compliance, KYC and reporting services | They do **not** call the ledger. `payment-service` asks compliance first. Reporting reads the ledger's events (FR-10). | 3 |
| The gateway | Sends each request to the right market cell (§1.5). It never reads ledger data. | 3 |

**Nobody else writes to the ledger's database.** Every other service uses the ledger's API only. The ledger never calls other services; it only answers.

> [!info] Phase 1 tip for testers
> In Phase 1, the deposit has no real source yet (SEPA comes in T35). Tests and the Postman collection play the role of `payment-service` and post `DEPOSIT` entries directly.

---

## 4. Architecture diagrams

### 4.1 Where the ledger sits (context)

Solid lines are Phase 1; dotted lines come later.

```mermaid
flowchart LR
    client([Mobile / web app])
    bo([Back-office])

    subgraph nostro [Nostro, one Git repo]
        cust[customer-service]
        acc[account-service]
        pay[payment-service]
        led[[ledger-service]]
        ledDb[(ledger DB<br/>PostgreSQL)]
        kafka{{Kafka}}
    end

    bank([Sponsor bank / SEPA])

    client --> acc
    client --> pay
    acc -- "create ledger accounts,<br/>read balances (REST)" --> led
    pay -- "post entries, holds,<br/>reversals (REST)" --> led
    led --> ledDb
    cust -.-> acc
    bo -.-> led
    led -. "LedgerEntryPosted<br/>(Phase 2)" .-> kafka
    pay -. "SEPA messages<br/>(T35+)" .-> bank
```

> [!tip] 💡 In plain words
> - The **app never talks to the ledger directly.** It asks `account-service` (the front desk) or `payment-service` (the cashier), and they ask the ledger.
> - The ledger is the **only one with a key to its database.**
> - The ledger **only answers, never calls.** That's why it can be built and tested first, alone.
> - **REST** = they talk with HTTP calls such as `POST /api/v1/...`. **Kafka** (later) is a notice board where the ledger will announce "money moved". **SEPA** is the European bank network.

### 4.2 What happens when an entry is posted (FR-2)

```mermaid
sequenceDiagram
    autonumber
    participant P as payment-service
    participant L as ledger-service
    participant DB as ledger DB

    P->>L: Post entry (Idempotency-Key, postings)
    L->>L: Stage A, the request alone:<br/>≥2 postings, amounts > 0 with right decimals,<br/>known currencies, debits = credits
    alt invalid
        L-->>P: 400/422 standard error (e.g. LDG1002)
    end
    L->>DB: Begin transaction
    L->>DB: Stage B: was this key used before?
    alt same key, same content
        L-->>P: 200, the original entry (no money moves)
    else same key, different content
        L-->>P: 422 LDG1004
    end
    L->>DB: Do all accounts exist, with matching currencies?
    L->>DB: Read the affected balances (safely against parallel requests)
    alt an account would go below 0
        L->>DB: Rollback
        L-->>P: 422 LDG2001
    end
    L->>DB: Save entry + postings + key, update balances
    L->>DB: Commit (all or nothing)
    L-->>P: 201, entry + new balances
```

> [!tip] 💡 In plain words: the careful cashier
> 1. **Read the paper.** At least 2 lines? Amounts above 0? Real currencies? Money out = money in? If not: "bad request", stop. Nothing is saved.
> 2. **Open the safe** (*begin transaction*). From now on, everything is saved or nothing is.
> 3. **Seen this ticket number before?** Same request → it's a retry, give back the old answer, don't pay again. Different request → refuse.
> 4. **Do the pots exist, in the right currency?**
> 5. **Look at the balances and lock them**, so nobody else changes them at the same moment (§2.10).
> 6. **Enough money?** If a customer would go below 0: close the safe without saving (*rollback*), answer "insufficient funds".
> 7. **Write it down** and **close the safe** (*commit*). Now it's final.
> 8. **Answer** with the entry and the new balances.

### 4.3 The life of held money (FR-8, Phase 2)

```mermaid
stateDiagram-v2
    direction LR
    state "Receiving account" as RECV
    AVAILABLE --> HELD: hold placed
    HELD --> RECV: hold captured (the payment is done)
    HELD --> AVAILABLE: hold released or expired
    RECV --> [*]
```

Each arrow is one normal journal entry. Next to the money, the ledger keeps **one record per hold**, so it knows which payment each held amount belongs to (decided 2026-12-18). Details in FR-8.

### 4.4 Markets and cells (Phase 3)

```mermaid
flowchart LR
    client([App])
    gw[Gateway<br/>finds the home market]
    kyc([KYC vendor])

    subgraph cellPL [Cell PL]
        payPL[payment-service]
        compPL[compliance-service<br/>rules of PL]
        ledPL[[ledger-service]]
        dbPL[(ledger DB PL)]
        payPL --> compPL
        payPL --> ledPL --> dbPL
    end

    subgraph cellDE [Cell DE]
        payDE[payment-service]
        compDE[compliance-service<br/>rules of DE]
        ledDE[[ledger-service]]
        dbDE[(ledger DB DE)]
        payDE --> compDE
        payDE --> ledDE --> dbDE
    end

    client --> gw
    gw --> payPL
    gw --> payDE
    payPL -. "cross-market transfer:<br/>two entries, never one transaction" .-> payDE
    compPL -.-> kyc
    compDE -.-> kyc
    ledPL -. "events" .-> repPL[reporting PL<br/>regulator PL]
    ledDE -. "events" .-> repDE[reporting DE<br/>regulator DE]
```

> [!tip] 💡 In plain words
> - The **gateway** looks at the customer's home market and sends the request to that market's cell.
> - Each cell has **its own ledger and its own database**. A cell never opens the database of another cell.
> - **Country rules live in `compliance-service`**, one per cell. The ledger does not know them.
> - A transfer between two markets is **two entries**, one in each ledger. The caller makes sure that both happen, or that the first is reversed (FR-12).

---

## 5. Business scenarios

These scenarios are the shared language between developer, tester and business. Examples 1–3 are also the Phase 1 integration test (§11, item 2).

### 5.1 Chart of accounts used in the scenarios

All in PLN.

| Code | Type | Normal side | Allow negative | Meaning |
|---|---|---|---|---|
| `CUST:A:AVAILABLE` | `LIABILITY` | Credit | No | Customer A's money |
| `CUST:B:AVAILABLE` | `LIABILITY` | Credit | No | Customer B's money |
| `BANK:SETTLEMENT:PLN` | `ASSET` | Debit | No | Nostro's money at the sponsor bank |
| `BANK:INCOME:FEES:PLN` | `INCOME` | Credit | No | Fees Nostro earned |

All four start at 0 (FR-1).

Example 7 adds the inter-cell accounts `BANK:INTERCELL:{MARKET}:{CURRENCY}` (type `ASSET`, allow negative = yes). They are described there.

### Example 1: customer A deposits 100.00 PLN

Money arrives from outside at Nostro's settlement account, and Nostro now owes it to A.

| Account | D | C |
|---|---|---|
| `BANK:SETTLEMENT:PLN` | 10000 | |
| `CUST:A:AVAILABLE` | | 10000 |

Debits 10000 = credits 10000 ✅. The settlement account (asset) grows by debit; A's account (liability) grows by credit.

### Example 2: A sends 30.00 PLN to B, plus a 1.00 PLN fee

```mermaid
flowchart LR
    A["CUST:A:AVAILABLE"] -- "30.00" --> B["CUST:B:AVAILABLE"]
    A -- "1.00 fee" --> F["BANK:INCOME:FEES:PLN"]
```

| Account | D | C |
|---|---|---|
| `CUST:A:AVAILABLE` | 3100 | |
| `CUST:B:AVAILABLE` | | 3000 |
| `BANK:INCOME:FEES:PLN` | | 100 |

Debits 3100 = credits 3100 ✅. One entry, three postings: the transfer and its fee succeed or fail **together**.

### Example 3: A tries to send 80.00 PLN to B

A has only 69.00. The entry is rejected with `LDG2001`, and **nothing** is saved: no entry, no postings, no balance change.

### Balances after examples 1–3

| Account | After 1 | After 2 | After 3 |
|---|---|---|---|
| `CUST:A:AVAILABLE` | 100.00 | 69.00 | 69.00 |
| `CUST:B:AVAILABLE` | 0.00 | 30.00 | 30.00 |
| `BANK:SETTLEMENT:PLN` | 100.00 | 100.00 | 100.00 |
| `BANK:INCOME:FEES:PLN` | 0.00 | 1.00 | 1.00 |

**Equation check (§2.2) after example 2:** assets 100.00 = liabilities (69.00 + 30.00) + income 1.00 ✅

> [!question] 🧠 Your exercise
> Work out the **reversal entry of example 2** with the recipe in FR-4. Write the 3 lines (account, D, C) and tell Claude. Then fill in what A's and B's balances become.

### Example 4: a retry after a lost answer (what-if)

Start: the state after example 2. `payment-service` posted example 2 with key `pay-002`, but the answer was lost. It sends exactly the same request again with `pay-002`.

**Expected:** HTTP 200 with the **original** entry (same entry ID). Balances stay A 69.00, B 30.00. There's still only one entry in the book.

*Variation:* the second request uses `pay-002` but with 40.00 instead of 30.00 → `LDG1004`, nothing changes.

### Example 5: two payments at the same second (what-if)

Start: A has 69.00, B has 30.00. Two requests arrive at the same moment, with different keys, each moving 40.00 from A to B.

**Expected:** exactly **one** succeeds, the other gets `LDG2001`. Final: A 29.00, B 70.00. Never A −11.00.

### Example 6: a wrong deposit is reversed

See the story in FR-4: a 50.00 deposit to the wrong customer, corrected by a reversal. The balance returns to its old value, and both entries stay visible.

### Example 7: a transfer between two markets (what-if, Phase 3)

Customer A is in the market `DE`. Customer B is in the market `FR`. Both accounts are in EUR, so no currency exchange is needed (CR-2). A sends 100.00 EUR to B.

Each cell writes **its own** entry. The two entries have the same business reference and different idempotency keys.

**Cell DE:**

| Account | D | C |
|---|---|---|
| `CUST:A:AVAILABLE` | 10000 | |
| `BANK:INTERCELL:FR:EUR` | | 10000 |

**Cell FR:**

| Account | D | C |
|---|---|---|
| `BANK:INTERCELL:DE:EUR` | 10000 | |
| `CUST:B:AVAILABLE` | | 10000 |

Each entry is balanced alone ✅. The inter-cell account is an `ASSET` with allow negative = yes. In cell DE it goes to **−100.00**: "we owe the market FR". In cell FR it goes to **+100.00**: "the market DE owes us". The two positions are settled later by a real payment between the two (CR-4).

If cell FR **refuses** the entry (for example B's account does not exist), the caller undoes the DE entry with a reversal (FR-4). If cell FR only times out, the caller does **not** undo anything: it sends the same request again with the same key until it gets a final answer (BR-12.8). Undoing after a timeout could give B the money while A gets it back, and money would be created. There is never one database transaction over two cells.

---

## 6. Functional requirements

Each FR follows the same pattern: **why** the business needs it → **in plain words** → **inputs** → **business rules (BR)** → **output** → **errors** → **acceptance criteria (AC)**.

### FR-1. Create a ledger account · Phase 1

**Why:** every movement needs pots to move money between. When a customer opens a bank account, the ledger needs a pot for that customer's money.

> [!tip] 💡 In plain words
> Creating a ledger account = **making a new empty pot with a name tag.** The pot starts at 0, holds one currency only, and is never thrown away.

**Inputs**

| Field | Required | Meaning | Example |
|---|---|---|---|
| code | Yes | Unique name tag (see convention below) | `CUST:123:AVAILABLE` |
| type | Yes | One of the 5 types (§2.2) | `LIABILITY` |
| currency | Yes | ISO 4217 code, from the list this market supports (BR-1.4) | `PLN` |
| allow negative | No (default **no**) | May the balance go below 0? | `false` |

**Account code convention**

| Pattern | Used for | Example |
|---|---|---|
| `CUST:{bankAccountId}:AVAILABLE` | A customer's spendable money | `CUST:123:AVAILABLE` |
| `CUST:{bankAccountId}:HELD` | A customer's blocked money (Phase 2) | `CUST:123:HELD` |
| `BANK:{PURPOSE}:{CURRENCY}` | Nostro's own accounts | `BANK:INCOME:FEES:PLN` |
| `BANK:INTERCELL:{MARKET}:{CURRENCY}` | The position against another market's cell (FR-12, Phase 3) | `BANK:INTERCELL:FR:EUR` |

**Business rules**

- **BR-1.1** The code is unique across the whole ledger. It may contain only capital letters, digits, `:`, `_` and `-`, up to 100 characters.
- **BR-1.2** The **normal side** is derived from the type (§2.4). The caller doesn't send it.
- **BR-1.3** A new account starts with balance **0**.
- **BR-1.4** The currency must be a real ISO 4217 code **and** one of the currencies the market supports. `XYZ` (not a currency), `XXX` and `XAU` (not money for an account) are rejected. The list is part of the market profile (FR-12), read from configuration, so a new currency is a configuration change, not a code change. The list is checked **only when an account is created**. An entry on an existing account is not checked against the list: its currency must equal the account's currency (BR-2.8), and that is enough. So removing a currency from the list stops new accounts in it, and existing accounts keep working.
- **BR-1.5** **Safe to retry:** creating an existing code again with the **same** type and currency returns the existing account, with no error and no second account.
- **BR-1.6** Creating an existing code with a **different** type or currency is rejected. Something is wrong at the caller.
- **BR-1.7** Customer accounts (`CUST:...`) must have allow negative = no.
- **BR-1.8** Accounts are **never deleted**. (Closing an account so it takes no new postings comes later.)

**Output:** the account with its code, type, normal side, currency, allow negative, balance (0) and creation time.

**Errors:** `NOS1000`, `LDG1001`, `LDG2003` (§8.3).

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-1.1 | No account `CUST:123:AVAILABLE` | It's created as `LIABILITY`, `PLN` | 201; balance 0; normal side credit; allow negative false |
| AC-1.2 | `CUST:123:AVAILABLE` exists as `LIABILITY`, `PLN` | The same request is sent again | 200; the same account; still only one account with that code |
| AC-1.3 | `CUST:123:AVAILABLE` exists as `LIABILITY`, `PLN` | It's sent again with currency `EUR` | 409 `LDG2003`; the account is unchanged |
| AC-1.4 | — | Currency `XYZ` | 400 `LDG1001`; nothing created |
| AC-1.5 | — | Type missing, or type `SAVINGS` | 400 `NOS1000` |
| AC-1.6 | — | A `CUST:...` code with allow negative = true | 400 `NOS1000` |
| AC-1.7 | — | Code `cust 123` (lower case, space) | 400 `NOS1000` |
| AC-1.8 | The market supports a short list (for example `PLN`, `EUR`, `USD`, `GBP`, `JPY`, `BHD`; the owner fixes it in NST-29) | Currency `XXX`, `XAU` or a code not on the list | 400 `LDG1001`; nothing created |

---

### FR-2. Post a journal entry · Phase 1 · ⭐ the heart of the service

**Why:** every money movement in the bank (deposit, transfer, fee) is recorded here. If this is wrong, every balance is wrong.

> [!tip] 💡 In plain words
> An entry = **one money movement written down**, made of lines (postings). Each line says *which pot, out (D) or in (C), how much.* The ledger checks the paper, makes sure nobody goes below 0, and writes everything down **in one go**, or not at all.

**Inputs**

| Field | Required | Meaning | Example |
|---|---|---|---|
| idempotency key | Yes | The caller's ticket number (§2.9). Up to 100 characters. | `pay-777` |
| business type | Yes | What happened. Phase 1 values: `DEPOSIT`, `TRANSFER_INTERNAL`, `FEE`. | `TRANSFER_INTERNAL` |
| business reference | Yes | The caller's ID of this event, up to 100 characters. **Not unique:** one transfer may later produce several entries (hold, then settle). | `TRF-2026-000777` |
| effective date | No (default: today, UTC) | The business day the entry counts for | `2026-10-19` |
| postings | Yes, 2 or more | Each: account code, side (`D`/`C`), amount (value + currency) | see §2.6 |

**Business rules: Stage A, checked on the request alone**

- **BR-2.1** At least **2 postings**.
- **BR-2.2** Every amount is **greater than 0**. The direction comes from the side, **never** from a minus sign.
- **BR-2.3** Every amount has exactly the currency's number of decimals (§2.8), and the currency is a real ISO 4217 code. (The market's list of BR-1.4 is not checked here. It controls new accounts only.)
- **BR-2.4** The entry is **balanced per currency**: for each currency, total debits = total credits.
- **BR-2.5** The business type is one of the allowed values. `REVERSAL` can't be posted here; only FR-4 creates reversals.
- **BR-2.6** The effective date isn't in the future.

**Business rules: Stage B, checked inside the transaction**

- **BR-2.7** **Idempotency** (§2.9): same key + same content → return the original entry, nothing moves. Same key + different content → `LDG1004`. "Same content" means the same business type, business reference, effective date and postings.
- **BR-2.8** All accounts exist, and each posting's currency equals its account's currency.
- **BR-2.9** **No overdraft:** after the entry, no account with allow negative = no may be below 0. If one would be, the **whole** entry is rejected (`LDG2001`). The check uses each account's **net** effect, so the same account may appear on more than one line. From Phase 2 there is one narrow exception: card payments the bank can't refuse (BR-8.9).
- **BR-2.10** **All or nothing:** the entry, its postings, the idempotency key and all balance changes are saved in **one** database transaction. A half-written entry never exists.
- **BR-2.11** **Concurrency:** 100 entries hitting the same account at the same moment give the **exact** correct final balance. No lost updates, and no request fails because of a deadlock. (This is the T15 test, the most important test in the project.)
- **BR-2.12** **Audit:** every entry records when it was created (UTC) and which service or user created it.

**Output:** the entry (ID, business type, reference, effective date, created at, postings) and the **new balances** of the affected accounts.

**Errors:** `NOS1000`, `LDG1001`, `LDG1002`, `LDG3001`, `LDG1003`, `LDG2001`, `LDG1004` (§8.3).

> [!warning] ⚠️ Trap: negative amounts
> "−30" for money out is how a banking app **displays** it. In the ledger it's always **D 3000**. A posting with amount `-30.00` is invalid (BR-2.2).

**Acceptance criteria** (accounts and balances from §5.1)

| ID | Given | When | Then |
|---|---|---|---|
| AC-2.1 | All accounts at 0 | Example 1 is posted | 201; settlement 100.00, A 100.00 |
| AC-2.2 | State after example 1 | Example 2 is posted | 201; A 69.00, B 30.00, fees 1.00 |
| AC-2.3 | — | An entry with only 1 posting | 400 `NOS1000`; nothing saved |
| AC-2.4 | — | A posting with amount `0.00` or `-5.00` | 400 `NOS1000` |
| AC-2.5 | — | Amount `"12.345"` in PLN | 400 `NOS1000` |
| AC-2.6 | — | D 3000, C 2900 | 422 `LDG1002`; nothing saved |
| AC-2.7 | `CUST:A:AVAILABLE` is PLN | A posting on it in `EUR` | 422 `LDG1003` |
| AC-2.8 | — | A posting on `CUST:ZZZ:AVAILABLE` (doesn't exist) | 422 `LDG3001` |
| AC-2.9 | A has 69.00 | Example 3 (80.00 to B) | 422 `LDG2001`; **no** balance changed, no entry saved |
| AC-2.10 | Example 2 posted with key `pay-002` | The same request, same key | 200; same entry ID; balances unchanged; one entry in the book |
| AC-2.11 | Example 2 posted with key `pay-002` | Key `pay-002`, amount 40.00 | 422 `LDG1004`; nothing changes |
| AC-2.12 | A has 69.00 | Two parallel requests of 40.00 each, different keys | Exactly one 201 and one `LDG2001`; A 29.00 |
| AC-2.13 | A has 1,000.00, B has 0 | 100 parallel transfers of 1.00 from A to B | All succeed; A 900.00, B 100.00, **every run** |
| AC-2.14 | — | Business type `REVERSAL` | 400 `NOS1000` |
| AC-2.15 | — | Effective date tomorrow | 400 `NOS1000` |

---

### FR-3. Entries are immutable · Phase 1

**Why:** auditors and the regulator must be able to see every change ever made. Changing history in a bank is a serious finding, and it destroys the proof that balances are right.

> [!tip] 💡 In plain words
> **Write in pen, never use an eraser.** Once saved, an entry can't be changed or deleted by anyone, through any door. A mistake is fixed by adding a new entry (FR-4).

**Business rules**

- **BR-3.1** No API operation updates or deletes an entry or a posting.
- **BR-3.2** Even the service's own database user can't UPDATE or DELETE entries or postings. The database itself refuses, so a bug or a hurried developer can't do it either.
- **BR-3.3** The only way to correct an entry is a reversal (FR-4), followed by a new correct entry if needed.
- **BR-3.4** The **stored balance** of an account does change. That's allowed: it isn't history, it's a summary of history (FR-5).

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-3.1 | An entry exists | Any HTTP method tries to change or delete it | The API offers no such operation (405 or 404) |
| AC-3.2 | Connected as the app's database user | UPDATE or DELETE on an entry or posting | The database rejects it with a permission error |

---

### FR-4. Reverse an entry · Phase 1

**Why:** people and systems make mistakes: a deposit booked to the wrong customer, a fee charged twice. The bank must undo the money effect **without** erasing history (FR-3).

> [!tip] 💡 In plain words
> A reversal is a **new** entry that is the **mirror image** of a wrong one: same accounts, same amounts, **D and C swapped**. The wrong entry stays in the book, and the two cancel each other out. Real life: a shop that charged you by mistake doesn't delete the charge; it posts a refund. Your statement shows both lines, and the net is 0.

**The recipe (always the same 3 steps)**

1. Copy **every** line of the wrong entry.
2. On each line, move the amount to the **other column**: D → C, C → D. Don't change accounts or amounts.
3. Save it as a new entry: business type `REVERSAL`, linked to the original entry's ID, with a reason.

**Inputs**

| Field | Required | Meaning | Example |
|---|---|---|---|
| entry ID | Yes | The entry to reverse | `41` |
| reason | Yes, 3–255 characters | Why, for the audit trail | `wrong customer` |
| idempotency key | Yes | As in FR-2 | `rev-41-1` |

**Business rules**

- **BR-4.1** The ledger builds the reversal itself with the recipe. The caller doesn't send postings.
- **BR-4.2** The reversal keeps the original's **business reference**, so searching by reference shows both entries. Its effective date is **today**, the day the correction happens.
- **BR-4.3** An entry can be reversed **only once** (`LDG2002`).
- **BR-4.4** A reversal can't itself be reversed (`LDG2004`). To redo the right thing, post a fresh normal entry.
- **BR-4.5** The no-overdraft rule (BR-2.9) still applies. If the customer has already spent the money, the reversal is rejected, and a human decides (a back-office case, later).
- **BR-4.6** Idempotency, all-or-nothing, concurrency and audit work exactly as in FR-2.
- **BR-4.7** Both entries show the link: the original says "reversed by #42", the reversal says "reverses #41".

**Story** (deliberately different from example 2, so the exercise in §5 stays yours). A deposit of 50.00 PLN was booked to Agshin by mistake. It belonged to someone else.

| Entry #41 `DEPOSIT` (the mistake) | D | C |
|---|---|---|
| `BANK:SETTLEMENT:PLN` | 5000 | |
| Agshin `CUST:123:AVAILABLE` | | 5000 |

| Entry #42 `REVERSAL` of #41, reason "wrong customer" | D | C |
|---|---|---|
| `BANK:SETTLEMENT:PLN` | | 5000 |
| Agshin `CUST:123:AVAILABLE` | 5000 | |

| Moment | Agshin's balance | What the book shows |
|---|---|---|
| Before | 20.00 | — |
| After #41 (mistake) | 70.00 | #41 |
| After #42 (reversal) | 20.00 | #41 **and** #42 |

```mermaid
flowchart LR
  E41["Entry #41 DEPOSIT<br/>D Settlement 5000<br/>C Agshin 5000"] -- "reversed by" --> E42["Entry #42 REVERSAL<br/>D Agshin 5000<br/>C Settlement 5000"]
  E42 -. "reverses" .-> E41
```

**Why each rule exists**

- *Only once:* reversing #41 twice would take 50 from Agshin twice, and that money never existed.
- *No reversal of a reversal:* it would just bring the mistake back.
- *No overdraft:* if Agshin already spent 20 of the 50, the reversal would push him to −30. The bank must decide how to recover it; the ledger mustn't silently create a debt.
- *Own idempotency key:* if the caller's network drops and it sends "reverse #41" again, there must not be a second reversal.

> [!warning] ⚠️ Traps
> - Flipping only **some** lines: the reversal won't balance.
> - Using **negative amounts** instead of swapping sides.
> - **Editing #41** to fix it (FR-3: pen, no eraser).

**Errors:** `LDG3002`, `LDG2002`, `LDG2004`, `LDG2001`, `LDG1004`, `NOS1000` (§8.3).

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-4.1 | Agshin 20.00; entry #41 posted (Agshin 70.00) | #41 is reversed with a reason | 201; new entry #42 `REVERSAL` with sides swapped; Agshin 20.00; #41 unchanged and shows "reversed by #42" |
| AC-4.2 | #41 already reversed | Reverse #41 again, **new** key | 409 `LDG2002`; nothing changes |
| AC-4.3 | #41 reversed with key `rev-41-1` | The same request, same key | 200; the same #42; still one reversal |
| AC-4.4 | #42 is a reversal | Reverse #42 | 422 `LDG2004` |
| AC-4.5 | #41 posted, then Agshin spent 60.00 (balance 10.00) | Reverse #41 | 422 `LDG2001`; nothing changes |
| AC-4.6 | — | Reverse entry 999999 (doesn't exist) | 404 `LDG3002` |
| AC-4.7 | — | Reverse without a reason | 400 `NOS1000` |

---

### FR-5. Get an account's balance · Phase 1

**Why:** the app shows the balance every time a customer opens it. It must be right **and** fast.

> [!tip] 💡 In plain words
> "How much is in this pot right now?" Don't add up 10,000 old lines on every app opening. Keep the **current number written on the pot**, and update it in the same save as every new entry. The nightly check (FR-9) makes sure that number still equals the sum of all lines.

**Business rules**

- **BR-5.1** Returns the account's code, type, currency, **current balance**, and the time it was read.
- **BR-5.2** One fast read: the balance is **stored**, and updated in the same transaction as the postings (BR-2.10). It is never calculated from all postings on request.
- **BR-5.3** The stored balance always equals the sum of the account's postings by the formula in §2.5 (checked by FR-9).
- **BR-5.4** The balance is shown with its normal-side sign: a positive number means the account holds money of its kind.

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-5.1 | State after example 2 | Get A's balance | 69.00 PLN |
| AC-5.2 | — | Get an unknown account code | 404 `LDG3001` |
| AC-5.3 | Any state | Sum all postings of A by the §2.5 formula | Equals A's stored balance |

---

### FR-6. List an account's postings (statement) · Phase 1

**Why:** customers see their history in the app; support staff answer "where did my money go?" with it.

> [!tip] 💡 In plain words
> This is the list you see in a banking app:
>
> | Date | What | Amount | Balance after |
> |---|---|---|---|
> | 18 Oct | Transfer | −31.00 | 69.00 |
> | 17 Oct | Deposit | +100.00 | 100.00 |
>
> The ledger gives the raw facts (side D/C, amount, running balance). Turning **D on a customer account** into "−31.00", and the reference into "Transfer to Leyla", is the job of `account-service` or the app, because the ledger doesn't know Leyla.

**Business rules**

- **BR-6.1** For each posting it returns: entry ID, business type, business reference, side, amount, effective date, created at, and the **running balance** (the account's balance right after this posting).
- **BR-6.2** Order: **newest first**, in the order postings were written.
- **BR-6.3** **Cursor pagination** (blueprint §5.4): default 20 items, maximum 100 per page. The next page is asked for as "items older than *this* one", so new postings arriving while the user scrolls cause **no duplicates and no gaps**.
- **BR-6.4** Optional filter: a date range on created-at date (inclusive).
- **BR-6.5** An account with no postings returns an empty list, not an error.
- **BR-6.6** (Phase 2) The steps of a hold are not statement lines: placing, releasing and expiring a hold are not payments. Open holds are shown as a separate "pending" list (BR-8.11).

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-6.1 | State after example 2 | Statement of A | 2 lines: newest D 3100 with running balance 69.00, then C 10000 with 100.00 |
| AC-6.2 | A has 25 postings | Page 1, size 20 | 20 newest lines and a cursor for the next page |
| AC-6.3 | Page 1 was read; then 3 new postings arrive | Page 2 with the cursor from page 1 | The 5 oldest lines: no line repeated, none missing |
| AC-6.4 | A brand-new account | Statement | Empty list, 200 |
| AC-6.5 | — | Page size 500 | 400 `NOS1000` |

---

### FR-7. Get one entry · Phase 1

**Why:** `payment-service` needs to ask "what did you post for transfer X?", for example after a timeout, and support staff need to see an entry in full.

**Business rules**

- **BR-7.1** By entry ID: returns the full entry with all postings, business type and reference, effective date, created at, created by, and its reversal links ("reverses #…" / "reversed by #…").
- **BR-7.2** By business reference: returns **all** entries with that reference (usually one; a reversed one gives two). An unknown reference returns an empty list.

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-7.1 | Example 2 posted | Get it by ID | All 3 postings, type `TRANSFER_INTERNAL`, its reference |
| AC-7.2 | #41 and its reversal #42 | Search by #41's business reference | Both entries, each linked to the other |
| AC-7.3 | — | Get entry 999999 | 404 `LDG3002` |

---

### FR-8. Holds: reserve money for a pending payment · Phase 2

**Why:** some payments are not finished at once. A card payment is approved in a few seconds, but the shop sends the final amount a day or more later. A payment to another bank (SEPA) is sent now and confirmed later. In between, the customer must not spend the same money twice, but the money has not left the bank yet. So the ledger puts the money aside: it **holds** it.

> [!tip] 💡 In plain words
> A **hold** puts money aside. The customer can't spend it, but it is still the customer's money. Later the hold ends in one of three ways: the money is **taken** (the payment is done), the money is **given back** (the payment was cancelled), or the hold **runs out** after some days and the money is given back.

**Decided on 2026-12-18** (owner; `docs/discussions/2026-12-18-cards-and-card-processors.md`, decisions D1 and D2):

1. The ledger keeps **two pots and a list.** Each customer has `CUST:{id}:AVAILABLE` (money the customer can spend) and `CUST:{id}:HELD` (money put aside). The ledger also keeps a **list of holds**, one record per payment. The pots keep the balances right; the list says which payment each held amount belongs to.
2. In a few card cases the bank **can't refuse** a payment, even when the customer's money is not enough. Only then may a balance go below 0 (BR-8.9).

**Why a list, and not only the pots:** A has 100.00 and pays 40.00 at a café and 20.00 for a taxi. Both are held: available 40.00, held 60.00. Then the taxi is cancelled. With only the pots, the ledger knows "60.00 is held", but not which part was the taxi. With the list, it finds the taxi's hold and gives back exactly its 20.00.

**What a hold record keeps**

| Field | Meaning | Example |
|---|---|---|
| hold ID | The ledger's ID of the hold | `H1` |
| account | The customer account whose money is held | `CUST:A:AVAILABLE` |
| amount | How much was put aside | 40.00 PLN |
| taken | How much has been taken so far | 0.00 |
| status | Where the hold is in its life (diagram below) | `PENDING` |
| ends at | When the hold runs out by itself | 2026-12-25 10:30 UTC |
| caller's reference | The caller's ID of the payment, to find the hold again | the card processor's authorization ID |

**The four moves.** Each move that moves money is one normal, balanced entry (FR-2).

| Move | Who starts it | What the caller sends | Money (the entry) | The hold after it |
|---|---|---|---|---|
| **Place** | the caller | account, amount, end time, reference, idempotency key | D `AVAILABLE` / C `HELD` | `PENDING` |
| **Capture** (take the money) | the caller | hold ID, amount, the account that receives the money, idempotency key | D `HELD` (up to what is left) and D `AVAILABLE` (any extra, BR-8.5) / C the receiving account | `PARTIALLY_CAPTURED` or `CAPTURED` |
| **Release** (give it back) | the caller | hold ID, idempotency key | D `HELD` / C `AVAILABLE`, for what is left | `RELEASED` |
| **Expire** (it runs out) | the ledger's own job | — | D `HELD` / C `AVAILABLE`, for what is left | `EXPIRED` |

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING: place
    PENDING --> PARTIALLY_CAPTURED: capture a part
    PARTIALLY_CAPTURED --> PARTIALLY_CAPTURED: capture a part
    PENDING --> CAPTURED: capture all
    PARTIALLY_CAPTURED --> CAPTURED: capture the rest
    PENDING --> RELEASED: release
    PARTIALLY_CAPTURED --> RELEASED: release the rest
    PENDING --> EXPIRED: end time passed
    PARTIALLY_CAPTURED --> EXPIRED: end time passed
    CAPTURED --> [*]
    RELEASED --> [*]
    EXPIRED --> [*]
```

**Business rules**

- **BR-8.1** Every move that moves money is a normal FR-2 entry with its own business type (for example `HOLD_PLACE`, `HOLD_CAPTURE`, `HOLD_RELEASE`, `HOLD_EXPIRE`; the final names are chosen when Phase 2 starts). These business types come only from the hold moves. The normal entry call (FR-2) refuses them, as it refuses `REVERSAL` (BR-2.5).
- **BR-8.2** The money the customer can spend is the balance of `CUST:{id}:AVAILABLE`. All of the customer's money, the **book balance**, is `AVAILABLE` + `HELD`.
- **BR-8.3** A hold is placed only if `AVAILABLE` covers it (the no-overdraft rule, BR-2.9). Otherwise it is refused (`LDG2001`) and nothing changes. For a card, this is "declined, not enough money".
- **BR-8.4** A hold can be taken in one go or in several parts, for example an online order sent in two parcels. The record counts what has been taken.
- **BR-8.5** The amount taken may be bigger than the hold, for example with a tip. The extra comes from `AVAILABLE`, and the no-overdraft rule applies to it, except in the cases of BR-8.9.
- **BR-8.6** Release and expiry give back **what is left** of the hold. A hold that is `CAPTURED`, `RELEASED` or `EXPIRED` is **closed**. A closed hold never changes again.
- **BR-8.7** Every hold has an end time, set by the caller. When it passes, the ledger's job gives back what is left and marks the hold `EXPIRED`. Typical end times for cards: about 7 days; for hotels and car rental about 30 days.
- **BR-8.8** Place, capture and release use an idempotency key, like every call that moves money (§2.9). The same request twice gives the same answer and moves money once.
- **BR-8.9** **Money the bank can't refuse: the only exception to BR-2.9.** In a few card cases, the card rules make the bank pay even when the customer's money is not enough:
  - the shop's final amount is bigger than the hold, and `AVAILABLE` can't cover the extra;
  - a final amount arrives **without** a hold: an offline payment (for example on a plane), or a hold that has already run out;
  - the card network approved a payment for the bank while the bank was down ("stand-in").

  Only for these cases, and only with a short, fixed list of business types, may the customer's `AVAILABLE` go below 0. Only one trusted caller may send them: `card-service` (how the ledger knows the caller is decided with login, Keycloak, later). After such an entry, the ledger publishes `AccountBelowZero` (FR-10, BR-10.5). The card service then blocks the card until the balance is 0 or more again, and the bank asks the customer for the money.
- **BR-8.10** A balance below 0 from BR-8.9 is a **debt** that the customer must pay back. It is not an overdraft product: Nostro still offers no overdrafts (§10.1). A normal payment, a transfer and a new hold are still refused when the money is not there.
- **BR-8.11** The statement (FR-6) shows only real money movements. Placing, releasing and expiring a hold are not statement lines. Open holds are shown as a separate "pending" list.
- **BR-8.12** The ledger doesn't know what a card is. A hold is a general feature: card payments and SEPA payments use the same moves.

**Story: the café and the taxi.** Start: A has 100.00 available. (Amounts in the entries are in minor units, as in FR-4.)

| Entry 1 `HOLD_PLACE`: hold H1, café | D | C |
|---|---|---|
| `CUST:A:AVAILABLE` | 4000 | |
| `CUST:A:HELD` | | 4000 |

| Entry 2 `HOLD_PLACE`: hold H2, taxi | D | C |
|---|---|---|
| `CUST:A:AVAILABLE` | 2000 | |
| `CUST:A:HELD` | | 2000 |

| Entry 3 `HOLD_RELEASE`: H2, the taxi is cancelled | D | C |
|---|---|---|
| `CUST:A:HELD` | 2000 | |
| `CUST:A:AVAILABLE` | | 2000 |

| Entry 4 `HOLD_CAPTURE`: H1, the café sends 44.00 (a 4.00 tip) | D | C |
|---|---|---|
| `CUST:A:HELD` | 4000 | |
| `CUST:A:AVAILABLE` | 400 | |
| `BANK:CARD:SETTLEMENT:PLN` | | 4400 |

| Moment | A available | A held | A book balance | H1 | H2 |
|---|---|---|---|---|---|
| Start | 100.00 | 0.00 | 100.00 | — | — |
| After entry 1 | 60.00 | 40.00 | 100.00 | `PENDING` | — |
| After entry 2 | 40.00 | 60.00 | 100.00 | `PENDING` | `PENDING` |
| After entry 3 | 60.00 | 40.00 | 100.00 | `PENDING` | `RELEASED` |
| After entry 4 | 56.00 | 0.00 | 56.00 | `CAPTURED` | `RELEASED` |

A's statement shows one line: the café payment, −44.00 (BR-8.11). While they were open, the café and the taxi were in the "pending" list. `BANK:CARD:SETTLEMENT:PLN` is the account where card payments wait until the card network is paid (discussion §6).

**The "can't refuse" case (BR-8.9).** A has 10.00 available and no hold. A purchase of 25.00 made on a plane, offline, arrives the next day:

| Entry 5 `CARD_FORCED_PAYMENT` (example name) | D | C |
|---|---|---|
| `CUST:A:AVAILABLE` | 2500 | |
| `BANK:CARD:SETTLEMENT:PLN` | | 2500 |

A's available balance is now −15.00. The ledger publishes `AccountBelowZero`, the card service blocks the card, and the bank asks A for the 15.00.

**Why each rule exists**

- *A list, not only the pots:* to take or give back exactly one payment's money (the taxi), and to know when each hold runs out.
- *A hold only when the money is there:* the bank never promises money the customer doesn't have.
- *Taking in parts, and taking more:* shops really send final amounts like that (two parcels, a tip).
- *A closed hold never changes:* changing it again would take or give money twice.
- *An end time for every hold:* without one, money could stay blocked forever.
- *The narrow exception:* the card rules force the bank to pay in these few cases. Writing the debt on the customer's account shows it honestly. Hiding it in a bank account would let the customer keep spending.
- *Hold steps are not statement lines:* the customer cares about payments, not about money being put aside and given back.

> [!warning] ⚠️ Traps
> - Giving money back **by amount** instead of **by hold ID**: two holds of 20.00 can't be told apart.
> - A hold **without an end time**.
> - Taking more than the hold **without** the no-overdraft check (only the BR-8.9 cases may skip it).
> - Letting **any** caller send the "can't refuse" business types.
> - Showing "hold placed" and "hold released" as **payments** in the statement.

**Errors:** `LDG2001` (not enough money), `LDG1004` (same key, other content), `NOS1000` (a bad request). New codes for "unknown hold" and "the hold is closed" are added to §8.3 when the Phase 2 API is designed.

**Acceptance criteria** (Phase 2)

| ID | Given | When | Then |
|---|---|---|---|
| AC-8.1 | A has 100.00 available | A hold of 40.00 is placed (café) | 201; hold H1 `PENDING`; A available 60.00, held 40.00 |
| AC-8.2 | A has 30.00 available | A hold of 40.00 is placed | 422 `LDG2001`; nothing changes |
| AC-8.3 | H1 40.00 and H2 20.00 are `PENDING` | H2 is released | H2 `RELEASED`; A available +20.00; H1 unchanged |
| AC-8.4 | H1 40.00 `PENDING`; A has 60.00 available | 44.00 is captured from H1 | H1 `CAPTURED`; A held 0.00, available 56.00; one balanced entry; the receiving account +44.00 |
| AC-8.5 | H1 40.00 `PENDING` | 25.00 is captured, later 15.00 | After the first: H1 `PARTIALLY_CAPTURED`, 25.00 taken. After the second: H1 `CAPTURED` |
| AC-8.6 | H1 40.00 `PARTIALLY_CAPTURED` (10.00 taken); its end time has passed | The expiry job runs | H1 `EXPIRED`; the 30.00 left goes back to available |
| AC-8.7 | H1 is `CAPTURED` | H1 is captured or released again | Refused; nothing changes |
| AC-8.8 | A hold was placed with key `card-auth-1` | The same request comes again with the same key | 200; the same hold; A's money is held once |
| AC-8.9 | A has 10.00 available and no hold | `card-service` sends a "can't refuse" entry of 25.00 | 201; A available −15.00; `AccountBelowZero` is published |
| AC-8.10 | A has 10.00 available | An entry of 25.00 with a normal business type takes money from A | 422 `LDG2001`; nothing changes |
| AC-8.11 | — | A "can't refuse" business type is sent through the normal entry call (FR-2) | 400 `NOS1000`; nothing changes |
| AC-8.12 | H1 placed, H2 placed and released, H1 captured with 44.00 | A's statement is read | One line: the café payment, −44.00. No lines for placing or releasing |

### FR-9. Nightly self-check · Phase 2

**Why:** even with all the rules, bugs happen. The bank must find a wrong book **before** a customer or auditor does.

Every night, the service checks its own books and raises an **alert** if any check fails:

1. For each currency, total debits = total credits across the whole ledger.
2. For each account, stored balance = the sum of its postings (BR-5.3).
3. No account with allow negative = no is below 0.
4. The audit chain is whole: each record holds the right hash of the one before it (FR-13).

The check runs **in each cell** on its own database. It reads every posting, so it runs on a **read replica** (§9.2.6), never on the main database, and payments never wait for it. Incident drill 4 (§9.2.4) shows why: the check is run once on the main database during a load test first.

### FR-10. Publish events · Phase 2 (needs Kafka, T33)

**Why:** other services (notifications, analytics, AML monitoring) want to react when money moves, without asking the ledger again and again.

- **BR-10.1** After an entry is committed, the ledger publishes `LedgerEntryPosted` (entry ID, business reference, postings).
- **BR-10.2** The event is saved in the **same transaction** as the entry (the *outbox pattern*), so it's never lost, and never sent for an entry that was rolled back.
- **BR-10.3** An event may arrive **more than once**; consumers must handle duplicates.
- **BR-10.4** Every event says which market cell it comes from (`marketCode` of the market profile). The reporting service of a market reads only the events of its own cell.
- **BR-10.5** When a customer account goes below 0 under BR-8.9, the ledger publishes `AccountBelowZero` (account, new balance, entry ID), so the card service can block the card and the bank can ask for the money.

### FR-11. Reconciliation with the sponsor bank · Phase 3

**Why:** Nostro's settlement account must match the real account at the sponsor bank, to the grosz, every day.

Import the daily `camt.053` statement, match each line to a posting, and put unmatched items into a `SUSPENSE` account for a human to resolve (blueprint §6.5). Out of scope until payments with the sponsor bank exist (T35+).

### FR-12. One ledger per market (cells) · Phase 3

**Why:** each country has its own law about where data may live and which rules apply. Nostro must open a new market without rewriting the ledger, and without mixing the data of two countries.

> [!tip] 💡 In plain words
> One country, one safe. The same accountant works in every safe by the same rules. The safes are never merged, and nobody carries money from one safe to another in one go. Each safe writes its own line.

**Business rules**

- **BR-12.1** Each market has its own **cell**: its own `ledger-service` instance and its own database.
- **BR-12.2** No cell reads or writes the database of another cell. Cells talk only through APIs and events.
- **BR-12.3** The **code is the same** in every cell. A cell differs only by its **market profile**: the market code, the supported currencies (BR-1.4) and the retention time of audit records (BR-13.4). There is no `if` on the market in the code.
- **BR-12.4** An account code is unique **inside a cell**. The same code may exist in two cells, and they are two different accounts.
- **BR-12.5** The ledger never decides the market of a customer. The gateway has already sent the request to the right cell. The market is **not** a field of any request.
- **BR-12.6** A transfer between two cells is **two normal entries (FR-2)**, one in each cell, with the same business reference and different idempotency keys. Each cell holds an inter-cell account for each other market and currency: `BANK:INTERCELL:{MARKET}:{CURRENCY}`, type `ASSET`, allow negative = yes. These accounts are created at setup, like every `BANK:` account (A4).
- **BR-12.7** There is never one database transaction over two cells. The sender's `payment-service` asks the **receiver's `payment-service`** to post the second entry. A cell never calls another cell's ledger directly.
- **BR-12.8** **Undo only on a final "no".** The first entry is reversed (FR-4) only when the receiver cell answers with a final business refusal (for example `LDG3001`, unknown account). A timeout or a `5xx` is **not** a "no": the receiver may have saved the entry. The caller sends the same request again with the **same** idempotency key, or asks for the entry by its business reference (FR-7), until it gets a final answer.
- **BR-12.9** The idempotency key of each side is **derived from the transfer id** (for example `trf-777-out` and `trf-777-in`), so every retry, even after a crash, is the same request.
- **BR-12.10** Only the minimum leaves the sender cell: the receiver's account reference, the amount, the currency and the transfer id. No name, no address.
- **BR-12.11** The two inter-cell positions mirror each other: `BANK:INTERCELL:FR:EUR` in cell DE plus `BANK:INTERCELL:DE:EUR` in cell FR is always **0** once both sides are posted. Each cell reports its positions, and the settlement check compares them (CR-4). No cell reads the other's database to check it.
- **BR-12.12** In the first version, a transfer between cells has **one currency** on both sides. Exchange between currencies is CR-2.
- **BR-12.13** The market profile is a file in Git, so a change goes through a reviewed pull request. It takes effect when the cell starts. At start, the cell compares the profile with the last one it saw and writes an audit event if it changed (FR-13).

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-12.1 | Cells DE and FR, A in DE has 100.00 EUR, B in FR has 0 | A sends 100.00 EUR to B (Example 7) | Both entries `201`. DE: A 0.00, `BANK:INTERCELL:FR:EUR` −100.00. FR: B 100.00, `BANK:INTERCELL:DE:EUR` +100.00 |
| AC-12.2 | Cell DE is running | The DE ledger tries to connect to the FR database | The connection is refused (no network route or no credentials) |
| AC-12.3 | The DE entry is saved | Cell FR answers `422 LDG3001` (B's account does not exist) | The DE entry is reversed. A has 100.00 again. Both DE entries stay visible. |
| AC-12.6 | The DE entry is saved | Cell FR times out, but it **did** save its entry | The caller sends the same request with the same key, gets the saved answer (`200`), and does **not** reverse. B has 100.00, A has 0.00, money exists once. |
| AC-12.7 | Example 7 is done | Both cells report their inter-cell positions | DE −100.00 plus FR +100.00 = 0 |
| AC-12.4 | The same build is started with the profile `DE` and with the profile `FR` | Both run the acceptance criteria of FR-1 | The same results, except for the supported currencies |
| AC-12.5 | The profile of cell DE does not list `JPY` | An account in `JPY` is created in cell DE | 400 `LDG1001` (BR-1.4) |

**Errors:** none new (§8.3).

### FR-13. Audit trail · Phase 2

**Why:** the regulator asks "who did this, and when?". The entries already answer it for money (BR-2.12, FR-3). Everything else the ledger does must be answered too.

> [!tip] 💡 In plain words
> A guest book at the door of the safe. Everyone who changes something writes their name, the time and what they did. Pages are numbered and each page repeats a stamp of the one before, so a torn-out page shows at once.

**Business rules**

- **BR-13.1** Every change that is not an entry, and every back-office read of customer-related data, writes an **audit event**: who (service or user), when (UTC), what (action and target), the old and the new value when something changed, and the `traceId`.
- **BR-13.2** Audit events are **append-only**. The application's database user cannot UPDATE or DELETE them (same idea as BR-3.2).
- **BR-13.3** Each event holds the **hash of the previous event** (a hash chain). A changed or removed event breaks the chain. The nightly check (FR-9) verifies the chain and raises an alert.
- **BR-13.4** Events are copied to an archive that nobody can change (object storage with a lock). They are kept for the **retention time of the market profile** (for example 5 years for AML).
- **BR-13.5** The audit event is saved in the **same transaction** as the change. If the change is rolled back, there is no audit event.
- **BR-13.6** An audit event holds **no personal data** beyond IDs: no names, no IBANs (NFR-8).

> [!warning] ⚠️ Trap: three different things
> The **audit event** says who changed what, kept for years. The **domain event** (`LedgerEntryPosted`, FR-10) tells other services that money moved. The **application log** helps a developer find a bug and is short-lived. Do not use one for the job of another.

**Acceptance criteria**

| ID | Given | When | Then |
|---|---|---|---|
| AC-13.1 | — | An account is created (FR-1) | Exactly one audit event: who, when, action `ACCOUNT_CREATED`, target the code, the `traceId` |
| AC-13.2 | Audit events exist | UPDATE or DELETE on the audit table with the app's user | The database rejects it |
| AC-13.3 | The chain is whole | One stored event is changed directly in the database | The nightly check raises an alert and names the event |
| AC-13.4 | — | A change fails and rolls back | No audit event for it |
| AC-13.5 | — | Any audit event is read | It contains no name and no IBAN |

**Errors:** none. There is no public endpoint in this phase. Back-office will read the events later.

---

## 7. Requirements at a glance

| FR | Name | Phase | Main callers |
|---|---|---|---|
| FR-1 | Create a ledger account | 1 | `account-service` |
| FR-2 | Post a journal entry ⭐ | 1 | `payment-service` |
| FR-3 | Entries are immutable | 1 | (rule for all) |
| FR-4 | Reverse an entry | 1 | `payment-service`, later back-office |
| FR-5 | Get a balance | 1 | `account-service` |
| FR-6 | Statement | 1 | `account-service` |
| FR-7 | Get one entry | 1 | `payment-service`, back-office |
| FR-8 | Holds | 2 | `payment-service` |
| FR-9 | Nightly self-check | 2 | (internal job) |
| FR-10 | Publish events | 2 | (Kafka consumers) |
| FR-11 | Reconciliation | 3 | (internal) |
| FR-12 | One ledger per market (cells) | 3 | gateway, `payment-service` |
| FR-13 | Audit trail | 2 | (internal), back-office later |

---

## 8. API (contract level)

### 8.1 Operations

REST, JSON, paths under `/api/v1` (blueprint §5.4). The architect proposed these URLs on 2026-11-01, because the owner asked for them. The request and response bodies in §8.4 are **examples**. Change them when you build each endpoint (roadmap step 3).

| Operation | FR | Method and URL | Called by |
|---|---|---|---|
| Create account | FR-1 | `POST /api/v1/accounts` | `account-service`, setup of `BANK:` accounts |
| Get account + balance | FR-5 | `GET /api/v1/accounts/{code}` | `account-service`, the app (through it) |
| Account statement | FR-6 | `GET /api/v1/accounts/{code}/postings` | `account-service`, back-office |
| Post entry | FR-2 | `POST /api/v1/journal-entries` + header `Idempotency-Key` | `payment-service` |
| Get entry | FR-7 | `GET /api/v1/journal-entries/{id}`, or `GET /api/v1/journal-entries?reference=...` | `payment-service`, back-office |
| Reverse entry | FR-4 | `POST /api/v1/journal-entries/{id}/reversals` + header `Idempotency-Key` | back-office, `payment-service` |

Three rules behind the names:

1. **Plural nouns, and the verb is the HTTP method.** The URL says `accounts`, never `createAccount`.
2. **No `PUT`, `PATCH` or `DELETE` anywhere.** Entries are immutable (FR-3) and accounts are never deleted (BR-1.8).
3. **Accounts are found by `code`**, entries by `id`. The URL says `journal-entries` because the table is `journal_entry` and the class is `JournalEntry`. One name everywhere.

### 8.2 Rules for every endpoint

- **Money on the wire:** `{"value": "30.00", "currency": "PLN"}`. The value is a **string** with exactly the currency's decimals, never a JSON number (§2.8).
- **Times:** UTC, ISO 8601 (`2026-10-19T10:15:00Z`). Dates: `2026-10-19`.
- **Errors:** one standard error shape for every error (§8.3). It always has a stable `code` and a `category`. The text may change. The code may not.
- **The idempotency key goes in the header** `Idempotency-Key`, not in the body. It is not business data. It only says "this is the same request as before". With the key in the header, the ledger compares the body as it is.
- **A missing or empty key gives `400`,** and nothing is processed. The key is at most 100 characters. This applies to `POST /journal-entries` and to the reversal.
- **`POST /accounts` has no key.** The account `code` is unique, so it does the same job (BR-1.5).
- **No market in any request.** The cell already knows its market from its profile (BR-12.5). A caller never sends a market, and the ledger never reads one.

### 8.3 Error codes

Every error has a **code** made of three letters and four digits, with no dash, for example `LDG2001`.

- The **three letters** say who owns the code. `LDG` is the ledger only. `NOS` is a **common** code: every Nostro service uses the same `NOS` code for the same problem.
- The **first digit** is the category: `1` VALIDATION, `2` BUSINESS, `3` NOT_FOUND, `4` SYSTEM.
- The **number never changes**. The **name** in the second column is only for people. It is the name used in the Java enum. Callers read the number.
- The HTTP statuses are a proposal; confirm or change them in your API design.

| Code      | Name                   | HTTP                            | When                                                                                                                                    | What the caller should do                                                    |
| --------- | ---------------------- | ------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------- |
| `LDG1001` | UNKNOWN_CURRENCY       | 400                             | Not an ISO 4217 code, or not supported in this market                                                                                                                    | Fix the request                                                              |
| `LDG1002` | UNBALANCED_ENTRY       | 422                             | Debits ≠ credits in some currency                                                                                                       | Fix the caller's bug                                                         |
| `LDG1003` | CURRENCY_MISMATCH      | 422                             | Posting currency ≠ account currency                                                                                                     | Fix the caller's bug                                                         |
| `LDG1004` | IDEMPOTENCY_KEY_REUSED | 422                             | Same key, different content                                                                                                             | Fix the caller: it reuses keys                                               |
| `LDG2001` | INSUFFICIENT_FUNDS     | 422                             | An account would go below 0                                                                                                             | Tell the customer; a business outcome, not a bug                             |
| `LDG2002` | ALREADY_REVERSED       | 409                             | The entry has already been reversed                                                                                                     | Nothing to do; look up the existing reversal                                 |
| `LDG2003` | ACCOUNT_CODE_CONFLICT  | 409                             | The code exists with a different type or currency                                                                                       | Investigate; never auto-retry                                                |
| `LDG2004` | REVERSAL_NOT_ALLOWED   | 422                             | Trying to reverse a reversal                                                                                                            | Post a new normal entry instead                                              |
| `LDG3001` | ACCOUNT_NOT_FOUND      | 404 on GET, 422 inside an entry | Unknown account code                                                                                                                    | Create the account first, or fix the code                                    |
| `LDG3002` | ENTRY_NOT_FOUND        | 404                             | Unknown entry ID                                                                                                                        | Check the ID                                                                 |
| `NOS1000` | VALIDATION_FAILED      | 400                             | A field is missing or malformed: amount ≤ 0, wrong decimals, fewer than 2 postings, bad code format, unknown business type, future date | Fix the request; don't retry as is                                           |
| `NOS1001` | MALFORMED_REQUEST      | 400                             | The body cannot be read: broken JSON, wrong type for a field, an empty body                                                             | Fix the request; don't retry as is                                           |
| `NOS1002` | METHOD_NOT_ALLOWED     | 405 (with `Allow`)              | The URL exists, but not with this HTTP method (for example `GET /accounts`)                                                             | Use the right method                                                         |
| `NOS1003` | UNSUPPORTED_MEDIA_TYPE | 415                             | The body is not JSON (`Content-Type` is missing or wrong)                                                                               | Send `application/json`                                                      |
| `NOS3001` | ENDPOINT_NOT_FOUND     | 404                             | The URL does not exist                                                                                                                  | Check the URL                                                                |
| `NOS4001` | INTERNAL_ERROR         | 500                             | A bug or an unexpected failure inside the ledger                                                                                        | Retry later with the **same** key; if it keeps failing, tell the ledger team |
| `NOS4002` | SERVICE_UNAVAILABLE    | 503 (with `Retry-After`)        | The database is down or the ledger is overloaded                                                                                        | Retry later with the **same** key                                            |

**One standard error.** Every error from the ledger has the same shape, on every endpoint. The shape never changes. Only the information inside it changes. The same shape is used by all Nostro services.

```json
HTTP/1.1 422 Unprocessable Entity
Content-Type: application/json

{ "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
  "timestamp": "2026-11-01T10:15:00Z",
  "error": {
    "status": "422",
    "code": "LDG2001",
    "category": "BUSINESS",
    "details": [
      { "target": "account:CUST:A:AVAILABLE",
        "violation": "WOULD_GO_BELOW_ZERO",
        "message": "The balance would be negative." } ] } }
```

**Outside `error`**

| Field | Meaning |
|---|---|
| `traceId` | Lets support find this request in the logs. It is also sent in a response header on every answer, good or bad. |
| `timestamp` | When the error happened (UTC). |

**Inside `error`: always present**

| Field | Meaning |
|---|---|
| `status` | The HTTP status, copied into the body, as **text** (for example `"422"`). The real HTTP status line stays a number. |
| `code` | The stable name. Callers read this. It never changes (§8.5). |
| `category` | The group: `VALIDATION`, `BUSINESS`, `NOT_FOUND` or `SYSTEM`. |
| `details` | A list. It is `[]` when there is nothing to add. |

There is **no** top-level `message`. `code` says what kind of problem it is, and `details` says which one exactly. The only text a caller gets is the fixed `message` of each `details` item.

**Each item in `details`: always the same three fields**

| Field | Meaning |
|---|---|
| `target` | What is wrong or involved. It is written as `where:name`. Split it at the **first** colon. |
| `violation` | A short fixed word, in capital letters. It comes from the list below. |
| `message` | One sentence for developers. It is **fixed for each `violation`**: the text is in the list below. |

The "where" in `target` is one of `header`, `body`, `path`, `query`, `account`, `entry` or `currency`. Examples: `header:Idempotency-Key`, `body:postings[1].amount.value`, `account:CUST:A:AVAILABLE`, `entry:42`, `currency:PLN`. Account codes contain colons, but the first colon always comes right after the "where" word, so it stays clear.

**The four categories**

- `VALIDATION`: the request itself is wrong. It is a bug at the caller. Fix it and do not send it again as it is. Codes: `NOS1000`, `LDG1001`, `LDG1002`, `LDG1003`, `LDG1004`, `NOS1001`, `NOS1002`, `NOS1003`.
- `BUSINESS`: the request is fine, but a rule says no. Do not retry. The customer may see the result. Codes: `LDG2001`, `LDG2003`, `LDG2002`, `LDG2004`.
- `NOT_FOUND`: the account or the entry does not exist. Codes: `LDG3001`, `LDG3002`, `NOS3001`.
- `SYSTEM`: the ledger failed. Send the same request again with the same key. Codes: `NOS4001`, `NOS4002`.

**What goes into `details`, by code**

For a wrong field (`NOS1000`, `LDG1001`), there is one item per wrong field. The `violation` is one of the field violations in the list below.

```json
"details": [
  { "target": "header:Idempotency-Key", "violation": "REQUIRED", "message": "A value is required." },
  { "target": "body:postings[1].amount.value", "violation": "WRONG_DECIMALS", "message": "The number of decimals does not match the currency." } ]
```

**The violation list and its messages**

The message is a business decision, not a developer's choice. The same problem gets the **same text** in every Nostro service and every endpoint. A developer does not write their own text in a validation annotation. The code holds the text in one place only: a single messages file, and the annotation points to it by key.

- A text may have a **placeholder** in `{curly braces}`. It is filled with a limit or a value that **we** own, never with a value the caller sent. So the rule "an error never repeats the values the caller sent" still holds.
- `target` already says **which** field is wrong, so the text does not name the field.
- A new violation is added to this list first, with its text. Then the code follows.
- Who owns it: `NOS` violations are common to all Nostro services. `LDG` violations are the ledger's own. (Today all of them are written in the ledger's list; the common ones move to the shared library with NST-38.)

*Field violations* (used with `NOS1000` and `LDG1001`):

| `violation`           | Owner | When                                                                                                                       | `message`                                             |
| --------------------- | ----- | -------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------- |
| `REQUIRED`            | `NOS` | The value is missing, empty or only spaces                                                                                 | `A value is required.`                                |
| `INVALID_FORMAT`      | `NOS` | The value is there, but its characters or shape are wrong (for example a code with a space or a lower-case letter)         | `The value has the wrong format.`                     |
| `TOO_LONG`            | `NOS` | A text is longer than the limit (for example a code over 100 characters)                                                   | `The value must be at most {max} characters long.`    |
| `OUT_OF_RANGE`        | `NOS` | A number or a count is outside what is allowed (for example amount ≤ 0, fewer than 2 postings, a future date)              | `The value is outside the allowed range.`             |
| `UNKNOWN_VALUE`       | `NOS` | The value is not in a **long** list of allowed ones, too long to show (for example currency `XYZ`)                         | `The value is not one of the allowed values.`         |
| `NOT_ONE_OF`          | `NOS` | The value is not in a **short, closed** list of allowed ones, so the list is shown (for example type `SAVINGS`)            | `The value must be one of: [{values}].`               |
| `WRONG_DECIMALS`      | `NOS` | The number of decimals does not fit the currency                                                                           | `The number of decimals does not match the currency.` |
| `INVALID_COMBINATION` | `NOS` | Each value is fine alone, but they cannot be used together (for example a `CUST:` code with allow negative = true, BR-1.7) | `These values cannot be used together.`               |

*Body violations* (used with `NOS1001`, exactly one item):

| `violation` | Owner | When | `target` | `message` |
|---|---|---|---|---|
| `UNREADABLE` | `NOS` | The body is not valid JSON, or it is empty | `body` | `The body is not valid JSON.` |
| `WRONG_TYPE` | `NOS` | The JSON is fine, but a known field has the wrong type (for example `"allowNegative": "yes"`, or a number where an object is expected) | `body:` + the field path, same style as `NOS1000` (for example `body:allowNegative`, `body:postings[1].amount`) | `The value has the wrong type.` |

Why `NOS1001` has a detail: the code alone does not tell the caller's developer **which** of the three cases it is, or which field. Good public APIs name the field, never the value. The parser's own text is **never** sent: it can contain the caller's values and Java class names.

*Business and rule violations* (one per code, see the table after this list):

| `violation` | Owner | `message` |
|---|---|---|
| `DEBIT_NOT_EQUAL_CREDIT` | `LDG` | `Debits and credits are not equal.` |
| `DIFFERENT_FROM_ACCOUNT` | `LDG` | `The currency is different from the account's currency.` |
| `CONTENT_DIFFERS` | `LDG` | `This key was already used with different content.` |
| `WOULD_GO_BELOW_ZERO` | `LDG` | `The balance would be negative.` |
| `TYPE_DIFFERS` | `LDG` | `The account exists with a different type.` |
| `CURRENCY_DIFFERS` | `LDG` | `The account exists with a different currency.` |
| `ALREADY_REVERSED` | `LDG` | `The entry was already reversed by entry {reversalEntryId}.` |
| `IS_A_REVERSAL` | `LDG` | `A reversal cannot be reversed.` |
| `NOT_FOUND` | `NOS` | `The item does not exist.` |

If two violations on **different** fields are found in one request, `details` lists both. If one field breaks two rules (for example it is too long **and** has a bad character), the field gets **one** item: the first of these that applies: `REQUIRED`, `TOO_LONG`, `INVALID_FORMAT`.

For the other codes, there is one item with this `target` and `violation`:

| Code | `target` | `violation` |
|---|---|---|
| `LDG1002` | `currency:PLN` | `DEBIT_NOT_EQUAL_CREDIT` |
| `LDG1003` | `body:postings[0].amount.currency` | `DIFFERENT_FROM_ACCOUNT` |
| `LDG1004` | `header:Idempotency-Key` | `CONTENT_DIFFERS` |
| `LDG2001` | `account:CUST:A:AVAILABLE` | `WOULD_GO_BELOW_ZERO` |
| `LDG2003` | `account:CUST:123:AVAILABLE` | `TYPE_DIFFERS` and/or `CURRENCY_DIFFERS` (one item for each difference; if both differ, two items, `TYPE_DIFFERS` first) |
| `LDG2002` | `entry:41` | `ALREADY_REVERSED` (the `message` names the reversal entry) |
| `LDG2004` | `entry:42` | `IS_A_REVERSAL` |
| `LDG3001` | `account:CUST:ZZZ:AVAILABLE` | `NOT_FOUND` |
| `LDG3002` | `entry:999999` | `NOT_FOUND` |
| `NOS1001` | `body` or `body:allowNegative` | `UNREADABLE` or `WRONG_TYPE` (see "Body violations") |
| `NOS1002`, `NOS1003`, `NOS3001`, `NOS4001`, `NOS4002` | none: `details` is `[]` | |

A system error looks like this:

```json
{ "traceId": "4bf92f3577b34da6a3ce929d0e0e4736",
  "timestamp": "2026-11-01T10:15:00Z",
  "error": {
    "status": "500",
    "code": "NOS4001",
    "category": "SYSTEM",
    "details": [] } }
```

**Rules for the content**

- The `message` in each `details` item is for developers. The app shows the customer its own text, chosen by `code`. The cause of a system error stays in the log, and `traceId` leads to it.
- An error never shows SQL, class names, stack traces or secrets. Those stay in the logs, and `traceId` leads to them.
- An error never repeats the values the caller sent.
- New optional fields may be added later. Callers ignore fields they do not know (§8.5).
- In the code, one `ErrorCode` list holds each code (number and name), its category and its status. The `NOS` codes sit in their own package that does not import ledger classes, so they can later move to a shared library (ticket NST-38). One error handler builds this answer. Nothing else builds errors.

**When the ledger does not process the request**

| What happened | What the caller sees | Was money moved? | What the caller does |
|---|---|---|---|
| The request is wrong | `400` | No | Fix the request. Do not send it again as it is. |
| A business rule says no | `409` or `422` | No | This is a normal answer. Do not retry. Tell the customer. |
| The ledger broke inside | `500 NOS4001` | No. An entry is saved fully or not at all (BR-2.10). | Send it again with the same key. |
| The database is down or busy | `503 NOS4002` | No | Wait, then send it again with the same key. |
| No answer at all (timeout) | nothing | **Unknown.** The entry may be saved, or not. | Send the same request again with the same key. The ledger never makes a second entry (§2.9). |

> [!tip] 💡 In plain words
> This is why the idempotency key exists. If the answer is lost, the caller cannot know what happened. So it asks again with the same key.

### 8.4 The endpoints, one by one

Each endpoint has four parts: the **business idea** (why it exists and who calls it), the **technical idea** (how it works inside), an **example** and a **diagram**. The rules themselves stay in §6.

```mermaid
flowchart LR
  AS["account-service"] -- "create account,<br/>read balance and statement" --> L
  PS["payment-service"] -- "post entry, get entry,<br/>reverse entry" --> L
  BO["back-office app"] -- "statement, get entry,<br/>reverse entry" --> L
  L["ledger-service<br/>/api/v1"] --> DB[("ledger DB")]
```

| Endpoint | Success | Main errors | Safe to send again because |
|---|---|---|---|
| `POST /accounts` | 201 new, 200 already there | 400, 409 | the `code` is unique (BR-1.5) |
| `GET /accounts/{code}` | 200 | 404 | a read changes nothing |
| `GET /accounts/{code}/postings` | 200 | 400, 404 | a read changes nothing |
| `POST /journal-entries` | 201 new, 200 same request again | 400, 422 | the `Idempotency-Key` header (§2.9) |
| `GET /journal-entries/{id}` and `?reference=` | 200 | 404 | a read changes nothing |
| `POST /journal-entries/{id}/reversals` | 201 new, 200 same request again | 400, 404, 409, 422 | the `Idempotency-Key` header |

#### 8.4.1 Create an account

**`POST /api/v1/accounts`** · FR-1 · Phase 1 · build this first

> [!tip] 💡 Business idea
> Make a **new empty account with a name tag** (the `code`). `account-service` calls it when a customer opens a bank account. It creates `CUST:123:AVAILABLE`. The bank's own accounts, like `BANK:SETTLEMENT:PLN`, are created once at setup (A4). Calling it twice with the same data is safe. The second call returns the same account.

**Technical idea**

- **No `Idempotency-Key` header here.** The `code` is already unique, so it does the job of the key (BR-1.5, BR-1.6).
- **The database decides, not Java.** The column `account.code` is `UNIQUE`. The service tries the insert. If the code already exists, it reads the old account and compares. Same type and currency: `200`. Different: `409 LDG2003`.
- **Why not check in Java first?** Two requests can arrive at the same moment. Both would pass the check. The database rule cannot be tricked.
- **The caller sends 4 fields.** The service creates the rest: the id, balance 0 (BR-1.3), the time and the creator.
- **The normal side** (debit or credit) comes from the type (BR-1.2). It is not stored.
- **Checks before the insert** (all `400`): the code pattern and length (BR-1.1), a real currency code (BR-1.4), a type from the list of 5, and a `CUST:` account never allows negative (BR-1.7).
- `201` has a `Location` header with the URL of the new account: `/api/v1/accounts/CUST:123:AVAILABLE`.

```json
POST /api/v1/accounts
{ "code": "CUST:123:AVAILABLE", "type": "LIABILITY", "currency": "PLN", "allowNegative": false }

201 Created
Location: /api/v1/accounts/CUST:123:AVAILABLE
{ "code": "CUST:123:AVAILABLE", "type": "LIABILITY", "normalSide": "CREDIT", "currency": "PLN",
  "allowNegative": false, "balance": { "value": "0.00", "currency": "PLN" },
  "createdAt": "2026-11-01T10:15:00Z" }
```

**Fields in the `201` and `200` answer.** The ledger fills every field itself, so **all seven are always present** and none is `null`. "Optional" exists only in the request (`allowNegative`). The names below are the exact JSON names.

| Field | Always present? | Type on the wire | Meaning | Example |
|---|---|---|---|---|
| `code` | Yes | text | The account's unique name tag, as sent | `CUST:123:AVAILABLE` |
| `type` | Yes | text, one of the 5 types | The account type (§2.2) | `LIABILITY` |
| `normalSide` | Yes | text | The side that makes the account bigger. Worked out from `type` (BR-1.2, §2.4), never sent by the caller | `CREDIT` |
| `currency` | Yes | text, ISO 4217 | The one currency of the account | `PLN` |
| `allowNegative` | Yes | `true` or `false` | May the balance go below 0? `false` if the caller did not send it | `false` |
| `balance` | Yes | object with `value` and `currency` | The balance now. `value` is **text** with the exact decimals of the currency (§2.8). A new account is `"0.00"` (BR-1.3), JPY is `"0"` | `{ "value": "0.00", "currency": "PLN" }` |
| `createdAt` | Yes | text, UTC time | When the ledger created the account | `2026-11-07T14:15:00Z` |

The answer has **no** id (the caller uses `code`), no `createdBy` and no `updatedAt` in Phase 1.

```mermaid
sequenceDiagram
    autonumber
    participant C as account-service
    participant L as ledger-service
    participant DB as ledger DB
    C->>L: POST /api/v1/accounts (code, type, currency)
    L->>L: Check the request: code pattern, known currency, type
    L->>DB: INSERT account with balance 0 (code is UNIQUE)
    alt code was free
        L-->>C: 201 + Location
    else code already exists
        L->>DB: Read the existing account
        alt same type and currency
            L-->>C: 200, the existing account
        else different type or currency
            L-->>C: 409 LDG2003
        end
    end
```

**The same call, step by step inside the service.** The happy path takes 6 steps and ends in `201`. The longest path takes 9 steps. If a step fails, the request leaves the flow and goes to one error handler. Nothing is saved after the failing step.

```mermaid
flowchart TD
  S1["1 Request arrives<br/>POST /api/v1/accounts"] --> S2["2 Controller reads the JSON body<br/>into a Java object"]
  S2 -- "broken JSON: 400" --> ERR
  S2 --> S3["3 Validate: code pattern, type,<br/>currency, CUST: rule"]
  S3 -- "invalid: 400" --> ERR
  S3 --> S4["4 Service creates the Account:<br/>new id, balance 0, createdAt, createdBy"]
  S4 --> S5["5 Repository: INSERT account<br/>ON CONFLICT code DO NOTHING"]
  S5 -- "database down: 503<br/>unexpected failure: 500" --> ERR
  S5 --> Q{"6 Was a row inserted?"}
  Q -- "yes" --> OK1["7a Answer 201 Created<br/>+ Location + the account"]
  Q -- "no: the code exists" --> S7["7b Read the existing account"]
  S7 --> Q2{"8 Same type and currency?"}
  Q2 -- "yes" --> OK2["9a Answer 200 OK<br/>the existing account"]
  Q2 -- "no: 409" --> ERR
  ERR["Error handler: one place builds the<br/>standard error with code, category and traceId"] --> OUT["Answer 400 / 409 / 500 / 503"]
```

| Step | What happens | Who does it | If it goes wrong |
|---|---|---|---|
| 1 | Tomcat (the web server) gets the request and finds the method for `POST /api/v1/accounts` | Spring MVC | No such URL or method: `404` / `405` |
| 2 | The JSON body becomes a Java object | Controller | Broken JSON: `400` |
| 3 | The fields are checked (BR-1.1, BR-1.4, BR-1.7) | Controller | `400 NOS1000` or `LDG1001` |
| 4 | The service fills in what the caller did not send: id, balance 0, time, creator | Service | |
| 5 | One `INSERT` into `account`. The `UNIQUE` code decides about duplicates. | Repository (`JdbcClient`) | Database down: `503`. A bug: `500`. |
| 6 | Did the `INSERT` add a row? | Service | |
| 7a | Yes: the account is new. Answer `201` with `Location`. | Controller | |
| 7b | No: the code exists. Read the old row. | Repository | |
| 8 | Compare type and currency with the request | Service | |
| 9a | Same: the caller is sending it again. Answer `200` with the old account. | Controller | |
| 9b | Different: answer `409 LDG2003`. | Error handler | |

> [!tip] 💡 In plain words
> The request walks through three rooms. The **Controller** reads the request and writes the answer. The **Service** decides. The **Repository** talks to the database. If anything goes wrong in any room, the request goes to the **error handler**. It writes one standard error answer. The caller never sees a Java error message.

**Responses**

| Status | `code` | When | Saved? |
|---|---|---|---|
| 201 | | New account created | Yes |
| 200 | | Same code, same type and currency (the caller sent it again) | Nothing changes |
| 400 | `NOS1000` | Missing field, bad code pattern, unknown type, `CUST:` code with allow negative = true | No |
| 400 | `LDG1001` | Not an ISO 4217 code | No |
| 409 | `LDG2003` | The code exists with a different type or currency | No |
| 500 / 503 | `NOS4001` / `NOS4002` | The ledger failed | No. Send the same request again. This is safe (BR-1.5). |

#### 8.4.2 Get an account and its balance

**`GET /api/v1/accounts/{code}`** · FR-5 · Phase 1

> [!tip] 💡 Business idea
> "How much money is in this account **right now**?" The app asks this every time a customer opens it. The answer must be right and fast. The number is stored on the account and changes with every entry. Nobody adds up old lines.

**Technical idea**

- **One row is read by `code`.** The unique `code` already has an index. The service returns the **stored** balance (BR-5.2). It never adds up the postings on a request. The nightly check (FR-9) proves that the stored number is still right.
- **Money is sent as a string.** The table stores whole minor units (`6900`). The API turns it into `"69.00"` (§2.8). One function does this for all endpoints.
- **The `code` is safe in a URL.** BR-1.1 allows only capital letters, digits, `:`, `_` and `-`. Nothing needs escaping.
- **No caching.** An old balance is a wrong balance. Send `Cache-Control: no-store`.
- Unknown code: `404 LDG3001`.

```json
GET /api/v1/accounts/CUST:A:AVAILABLE

200 OK
{ "code": "CUST:A:AVAILABLE", "type": "LIABILITY", "normalSide": "CREDIT", "currency": "PLN",
  "balance": { "value": "69.00", "currency": "PLN" }, "readAt": "2026-11-01T10:16:00Z" }
```

**Responses**

| Status | `code` | When |
|---|---|---|
| 200 | | The account and its stored balance |
| 404 | `LDG3001` | Unknown code |
| 500 / 503 | `NOS4001` / `NOS4002` | The ledger failed. A read changes nothing, so send it again freely. |

#### 8.4.3 Account statement

**`GET /api/v1/accounts/{code}/postings?limit=20&cursor=...&from=2026-10-01&to=2026-10-31`** · FR-6 · Phase 1

> [!tip] 💡 Business idea
> The history list in the banking app: date, what, amount, balance after. The ledger gives the raw facts: the side (`D` or `C`), the amount and the balance after. `account-service` or the app turns them into "−31.00" and "Transfer to Leyla" (FR-6).

**Technical idea**

- **Cursor paging, not page numbers.** The next page is asked as "lines older than the last one you saw". With page numbers, new lines that arrive while the user scrolls push the old lines down. The user would see the same line twice (AC-6.3).

| | Page numbers | Cursor |
|---|---|---|
| Next page means | "skip the first 20 lines" | "lines older than the last one you saw" |
| New lines arrive meanwhile | lines repeat or are skipped | no effect |
| Speed on page 500 | the database skips 10,000 rows | the same as page 1 |

- **The query:** this account's postings, older than the cursor, newest first, with a limit. The service asks for one extra row. That row only tells whether a next page exists. It is not sent. The cursor is just a text for the caller. What is inside can change later.
- **Limits:** 20 by default, 100 at most (BR-6.3). A limit of `500` gives `400` (AC-6.5). A new account gives `200` with an empty list (BR-6.5). An unknown account gives `404`.
- The answer also needs the business type and the reference, so the query reads `journal_entry` too.

> [!info] Decided (v2.2): what the statement needs in the tables
> The applied migrations `V1` to `V4` never change. Each change is a new migration file.
> 1. **Sort order.** `posting_id` is a random UUID, so it cannot tell which posting is newer. Each posting gets a `position`: a number from a database sequence that grows with every new posting.
> 2. **Date filter (BR-6.4).** Each posting gets a copy of its entry's `created_at`. It is written once with the posting and never changes, so the statement does not need to read `journal_entry` to filter by date.
> 3. **Balance after (BR-6.1).** Each posting stores `balance_after` when it is written. The balance is already known at that moment, and the posting never changes later (FR-3). Calculating it on every read would get slower every month.
> 4. **The index:** `posting(account_id, created_at, position)`. The cursor holds `created_at` and `position` of the last line seen. §9.2.3 lists it with all other queries.
>
> Items 1 to 3 are **copies** of facts that exist elsewhere (denormalization). They are safe because a posting is never changed (FR-3), and FR-9 checks the balances.

```json
GET /api/v1/accounts/CUST:A:AVAILABLE/postings?limit=2

200 OK
{ "items": [
    { "entryId": "…", "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000777",
      "side": "D", "amount": { "value": "31.00", "currency": "PLN" },
      "effectiveDate": "2026-10-19", "createdAt": "2026-10-19T10:15:00Z",
      "balanceAfter": { "value": "69.00", "currency": "PLN" } },
    { "entryId": "…", "businessType": "DEPOSIT", "reference": "DEP-1",
      "side": "C", "amount": { "value": "100.00", "currency": "PLN" },
      "effectiveDate": "2026-10-18", "createdAt": "2026-10-18T09:00:00Z",
      "balanceAfter": { "value": "100.00", "currency": "PLN" } } ],
  "nextCursor": null }
```

```mermaid
sequenceDiagram
    participant A as App
    participant L as ledger-service
    A->>L: GET postings?limit=20
    L-->>A: the 20 newest lines + nextCursor
    Note over L: 3 new postings arrive meanwhile
    A->>L: GET postings?limit=20&cursor=(from page 1)
    L-->>A: the next 20 older lines: none repeated, none missing
```

**Responses**

| Status | `code` | When |
|---|---|---|
| 200 | | A page of lines (an empty list is fine, BR-6.5) |
| 400 | `NOS1000` | Limit above 100 or below 1, a broken cursor, a bad date |
| 404 | `LDG3001` | Unknown account code |
| 500 / 503 | `NOS4001` / `NOS4002` | The ledger failed. Send it again freely. |

#### 8.4.4 Post an entry

**`POST /api/v1/journal-entries`** with header `Idempotency-Key` · FR-2 · Phase 1 · ⭐ the heart of the service

> [!tip] 💡 Business idea
> **One money movement, written as lines.** Each line says which account, debit or credit, and how much. `payment-service` calls it for every deposit, transfer and fee. The ledger checks the lines and checks that nobody goes below 0. Then it saves everything together, or nothing. The steps are in §4.2. Read that first.

**Technical idea**

- **Two stages.** Stage A checks only the request. For example: at least 2 postings, amounts above 0, the right decimals, debits equal credits. It answers `400` or `422` before it touches the database. Stage B runs in one database transaction (BR-2.10). If something fails, everything is undone.
- **The key header is required.** If it is missing, answer `400` and stop. Without the key the ledger cannot tell a second try from a new request.
- **The key is saved in the same transaction as the entry.** The key is the primary key, so the same key cannot be saved twice. Then the ledger compares the content. Same content: `200` with the saved first answer. Different content: `422 LDG1004`. If the server crashes in the middle, neither the key nor the entry exists. The next try starts clean.
- **Money is a whole number inside.** `"31.00"` becomes `3100`, using the decimals of the currency. "Debits equal credits" is checked in whole numbers, per currency. No numbers with fractions anywhere.
- **Balances change while the account rows are locked.** The service locks the accounts (`SELECT ... FOR UPDATE`). It calculates the net change of each account and checks the overdraft rule (BR-2.9). Then it updates the balance. If it read the balance in Java, added the amount and wrote it back, parallel requests would lose updates (BR-2.11, AC-2.13).
- **Lock in a fixed order.** Request 1 moves A to B. Request 2 moves B to A. If each one locks in the order of its own lines, each waits for the other forever (a deadlock). If both lock in alphabetical order of the account code, the second one simply waits.
- **Keep the lock short.** All checks that need no database (Stage A) run **before** the transaction. Inside it: lock, check, write, commit. Nothing slow (no call to another service) happens while rows are locked. Every millisecond inside the lock is a millisecond the next payment on the same account waits (§9.2.5).

```mermaid
sequenceDiagram
    participant T1 as Request 1 (A to B)
    participant T2 as Request 2 (B to A)
    participant DB as ledger DB
    T1->>DB: lock account A
    T2->>DB: lock account A (waits)
    T1->>DB: lock account B
    T1->>DB: save + commit (A and B released)
    T2->>DB: lock account B
    T2->>DB: save + commit
    Note over T1,T2: Both lock in code order, so the second request waits instead of deadlocking
```

- **Status codes:** `201` new entry. `200` the same request again. `400` errors found in Stage A (`NOS1000`, `LDG1001`). `422` business errors (`LDG1002`, `LDG3001`, `LDG1003`, `LDG2001`, `LDG1004`).
- `created_by` (BR-2.12): in Phase 1 it is a fixed caller name. The real name comes with login (§10.1).

```json
POST /api/v1/journal-entries
Idempotency-Key: pay-002
{ "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000777", "effectiveDate": "2026-10-19",
  "postings": [
    { "account": "CUST:A:AVAILABLE",  "side": "D", "amount": { "value": "31.00", "currency": "PLN" } },
    { "account": "CUST:B:AVAILABLE",  "side": "C", "amount": { "value": "30.00", "currency": "PLN" } },
    { "account": "BANK:INCOME:FEES:PLN", "side": "C", "amount": { "value": "1.00", "currency": "PLN" } } ] }

201 Created
Location: /api/v1/journal-entries/{new entry id}
{ "entryId": "…", "businessType": "TRANSFER_INTERNAL", "reference": "TRF-2026-000777",
  "postings": [ … ],
  "balances": [ { "account": "CUST:A:AVAILABLE", "balance": { "value": "69.00", "currency": "PLN" } }, … ] }
```

**Responses**

| Status | `code` | When | Saved? |
|---|---|---|---|
| 201 | | New entry posted | Yes, with all balance changes |
| 200 | | The same key and the same content as before: the saved first answer | Nothing changes |
| 400 | `NOS1000` | Fewer than 2 postings, amount ≤ 0, wrong decimals, future date, `REVERSAL` as type, **missing `Idempotency-Key` header** | No |
| 400 | `LDG1001` | Not an ISO 4217 code | No |
| 422 | `LDG1002` | Debits ≠ credits in some currency | No |
| 422 | `LDG3001` | A posting names an unknown account | No |
| 422 | `LDG1003` | A posting's currency ≠ its account's currency | No |
| 422 | `LDG2001` | An account would go below 0 | No. Not even partly. |
| 422 | `LDG1004` | Same key, different content | No |
| 500 / 503 | `NOS4001` / `NOS4002` | The ledger failed | No. Send it again with the **same** key. |

#### 8.4.5 Get an entry

**`GET /api/v1/journal-entries/{id}`** and **`GET /api/v1/journal-entries?reference=...`** · FR-7 · Phase 1

> [!tip] 💡 Business idea
> "What did you write for transfer X?" `payment-service` asks this after a timeout, when it does not know if the entry was saved. Support staff use it to see one entry with all its lines.

**Technical idea**

- **Two ways in.** The entry `id` is unique, so it gives one entry. The business `reference` is **not** unique (BR-7.2). One transfer can have a hold, a settlement and a reversal. So the reference gives a list. The list is empty if the reference is unknown. Both ways only read, so they are safe to repeat.
- **Reversal links.** The link is saved once, on the **reversal's** row (`reversed_entry_id`). "Reverses #41" is read from that row. "Reversed by #42" is found by searching for the row whose `reversed_entry_id` is this entry (BR-4.7). That search needs an index on `reversed_entry_id`. It is a **unique** index, so the database itself also refuses a second reversal of the same entry (BR-4.3). The search by reference needs an index on `reference`, and the postings of an entry need an index on `posting.journal_entry_id` (§9.2.3).
- Unknown id: `404 LDG3002`.
- After a timeout, the safest step is to send the **original POST again with the same key**. It returns the saved answer, or creates the entry if it was not saved. Use `GET` to look. Do not use it to decide whether to send again.

```mermaid
flowchart LR
  Q1["GET /journal-entries/42"] --> E42["entry 42 REVERSAL<br/>with all postings"]
  E42 -- "reverses" --> E41["entry 41 DEPOSIT"]
  Q2["GET /journal-entries?reference=TRF-1"] --> LST["list: entry 41 and entry 42"]
```

**Responses**

| Status | `code` | When |
|---|---|---|
| 200 | | By id: the entry with its postings and reversal links. By reference: a list (empty if the reference is unknown). |
| 400 | `NOS1000` | Neither an id nor a `reference` was given |
| 404 | `LDG3002` | Unknown id (a search by reference never gives 404) |
| 500 / 503 | `NOS4001` / `NOS4002` | The ledger failed. Send it again freely. |

#### 8.4.6 Reverse an entry

**`POST /api/v1/journal-entries/{id}/reversals`** with header `Idempotency-Key` · FR-4 · Phase 1

> [!tip] 💡 Business idea
> Undo the money effect of a wrong entry **without erasing it** (FR-3). The ledger writes a **new** entry that is a mirror: same accounts, same amounts, `D` and `C` swapped. The wrong entry stays. The two cancel each other. Back-office staff use it when a deposit was booked to the wrong customer. `payment-service` uses it when a payment fails after the money moved.

**Technical idea**

- **Why `POST .../reversals` and not `DELETE`.** Nothing is deleted. The call creates a new entry (#42) that belongs to entry #41.
- **The caller sends only the reason** (3 to 255 characters) and the key. The service reads #41, copies every line and swaps the sides (BR-4.1). It saves the new entry with type `REVERSAL`, `reversed_entry_id` = #41 and the same reference (BR-4.2).
- **One saving routine for both endpoints.** After the lines are built, saving works exactly like §8.4.4: the same transaction, the same locks, the same overdraft check, the same key handling (BR-4.5, BR-4.6). The code should call one shared routine and not copy it.
- **"Only once" must be guarded by the database.** Today `reversed_entry_id` has no unique rule. Two people click "reverse #41" at the same moment, with different keys. Both could pass a Java check and make two reversals. The fix is a new migration `V5` with a unique rule on `reversed_entry_id`. Rows with `NULL` do not count, so normal entries are fine. The loser gets `409 LDG2002`. It is the same idea as the account code: the database rule is the guard, and the Java check only gives a friendly message.
- **Order of the checks:** unknown id: `404`. The entry is itself a reversal: `422 LDG2004`. Already reversed: `409 LDG2002`. The mirror entry would push someone below 0: `422 LDG2001`.
- `201` has a `Location` header with the new entry. The same key again gives `200` and the same entry.

```json
POST /api/v1/journal-entries/41/reversals
Idempotency-Key: rev-41-1
{ "reason": "wrong customer" }

201 Created
Location: /api/v1/journal-entries/42
{ "entryId": "42", "businessType": "REVERSAL", "reverses": "41", "reason": "wrong customer",
  "postings": [ … sides swapped … ] }
```

```mermaid
sequenceDiagram
    autonumber
    participant C as caller
    participant L as ledger-service
    participant DB as ledger DB
    C->>L: POST /journal-entries/41/reversals (Idempotency-Key, reason)
    L->>DB: Begin transaction, key seen before?
    L->>DB: Read entry 41 and its postings
    alt entry 41 not found
        L-->>C: 404 LDG3002
    else entry 41 is itself a reversal
        L-->>C: 422 LDG2004
    else entry 41 already reversed
        L-->>C: 409 LDG2002
    end
    L->>L: Build entry 42: every line copied, D and C swapped
    L->>DB: Lock accounts in code order, overdraft check, save, commit
    L-->>C: 201 entry 42 (reverses 41)
```

**Responses**

| Status | `code` | When | Saved? |
|---|---|---|---|
| 201 | | The reversal entry was created | Yes |
| 200 | | The same key was used before: the saved first answer | Nothing changes |
| 400 | `NOS1000` | Reason missing or not 3–255 characters, **missing `Idempotency-Key` header** | No |
| 404 | `LDG3002` | Unknown id | No |
| 409 | `LDG2002` | This entry already has a reversal | No |
| 422 | `LDG2004` | The entry is itself a reversal | No |
| 422 | `LDG2001` | The mirror entry would push an account below 0 | No |
| 422 | `LDG1004` | Same key, different content | No |
| 500 / 503 | `NOS4001` / `NOS4002` | The ledger failed | No. Send it again with the **same** key. |

#### 8.4.7 What the API does not offer, on purpose

| Missing | Why |
|---|---|
| `PUT`, `PATCH` on entries or postings | Entries are immutable (FR-3). A mistake is fixed with a reversal and a new entry. |
| `DELETE` on anything | Accounts are never deleted (BR-1.8). Entries are never deleted (FR-3). |
| Changing an account's balance directly | A balance is a summary of postings. It changes only inside an entry (BR-3.4). |
| "Set the balance to X" | There is no such banking operation. The correct way is an entry with a business reason. |

Calling an unsupported method on these URLs gives `405` (or `404`), as AC-3.1 expects.

### 8.5 How the API changes over time

This document describes Phase 1. Later the API will grow. An account may get a `description`. There will be new business types and new endpoints, like holds (FR-8). One rule for every change: **callers that already run must not break.** Other teams deploy those callers, on other days.

```mermaid
flowchart TD
  A["New requirement:<br/>a new field or a new feature"] --> B{"Can an old caller<br/>keep working unchanged?"}
  B -- "yes: optional field, new endpoint" --> C["Add it. Update the FRD, the tests and<br/>the migration. Deploy the ledger first."]
  B -- "no: rename, remove, new required field" --> D{"Can we add the new one<br/>and keep the old one for now?"}
  D -- "yes" --> E["Expand: add the new one, keep the old one,<br/>mark the old one deprecated.<br/>Contract: remove it when no caller uses it."]
  D -- "no" --> F["New version /api/v2.<br/>Run v1 and v2 side by side<br/>until every caller has moved."]
```

**Which changes are safe**

| Change | Example | Breaks callers? | What to do |
|---|---|---|---|
| New **optional** request field | `description` on an account | No | Add it with a default. Old callers do not send it. |
| New field in a **response** | `updatedAt` | No, if callers ignore fields they do not know | Add it. Rule 1 below. |
| New endpoint | `POST /api/v1/holds` | No | Add it. |
| New **value** in an enum | business type `CARD_PAYMENT` | It can break callers that react to each value | Tell the callers first. A caller must treat an unknown value as "other" and not crash. |
| New **required** request field | an exchange rate | Yes | First add it as optional with a default. Make it required only when every caller sends it. |
| Rename or remove a field, change its type (`"30.00"` to `30.0`), change its meaning | `code` renamed to `accountCode` | Yes | Expand and contract, or a new version (see the diagram). |
| Change an error `code` | `LDG2001` renamed | Yes | Callers read the codes (§8.2). Never rename them. |

**Three rules for fields**

1. **Callers ignore fields they do not know in a response.** Then adding a field to a response is safe.
2. **The ledger rejects unknown fields in a request** with `400`. A typo like `allowNegatve` must not silently become the default `false`. Spring Boot allows unknown fields by default, so turn this on when you build the controller.
3. **A new field starts optional, with a default.**

**The tables change the same way: expand first, contract later.** During a deploy, the old and the new version of the service run together for a short time. Both must work with the same tables. Flyway files are never edited (`V1` to `V4` are applied), so a new field is a new file:

| Step | What | Example for `description` |
|---|---|---|
| 1 | Expand: add the column as **nullable** (or with a default) | `V5__add_account_description.sql` |
| 2 | Deploy code that writes and reads it | The old code still works with the new column |
| 3 | Fill the old rows, if the business needs it | A migration or a one-time script |
| 4 | Contract: only now `NOT NULL`, if ever | `V6__...` |

**How a real team makes such a change**

1. **Someone asks** (the product owner, or another team). It is written down as a change request (see CR-1 in §10.4).
2. **Refinement:** a user story, acceptance criteria, which FRs and which callers are affected, and one decision: breaking or not.
3. **This document changes first:** the FR, the example JSON and a new row in §14.
4. **Tests first** for the new acceptance criteria. Then the migration. Then the code.
5. **Deploy the ledger first,** then the callers. A breaking change keeps the old version running until every caller has moved.
6. **Deprecate in the open:** the old version gets an end date. The team checks the logs to see who still calls it before removing it.

> [!tip] 💡 In plain words
> Adding something never hurts a caller who does not know about it. Taking something away, or changing what it means, always does. So a good team **adds first, removes much later, and writes down the date.**

**What Phase 1 does:** nothing extra. There is no `/api/v2` and there are no version headers. Just follow the three rules, make new fields optional, and never reuse a field name for a different meaning.

---

## 9. Non-functional requirements

### 9.1 The list

| ID | Requirement | Why it matters |
|---|---|---|
| NFR-1 | **Correctness beats speed.** | A wrong balance is a critical incident; a slow one is only an annoyance. |
| NFR-2 | **No floating point** for money anywhere: not `double`, not `float`. Whole minor units inside, a string on the wire. | 0.1 + 0.2 ≠ 0.3 in floating point (§2.8). |
| NFR-3 | **Concurrency-safe:** the 100-thread test (AC-2.13, T15) passes **every** time, not just once. | Race conditions show up rarely in tests and often in production. |
| NFR-4 | **Own database:** the ledger has its own PostgreSQL database; no other service reads or writes it directly. Each market has its own ledger database (FR-12). | Only then can the ledger guarantee its rules. |
| NFR-5 | **Audit:** every entry records when it was created (UTC) and which service or user created it. | Regulators ask "who did this?". |
| NFR-6 | **Times in UTC**, ISO 8601 on the wire. | No confusion with time zones and daylight saving. |
| NFR-7 | **Tested:** unit tests for the rules, integration tests against a real Postgres (Testcontainers, T14), and the concurrency test. Every AC in §6 has at least one test. | The ACs are the proof that the service does what this document says. |
| NFR-8 | **Traceable:** every request has a correlation ID, and logs show the entry ID and business reference, never customer personal data. | Support can follow one payment through all services. |
| NFR-9 | **Data residency:** the data of a market (database, backups, logs, events) stays in that market's region. | A regulator can forbid the data to leave the country (§1.5). |
| NFR-10 | **One code for all markets:** no `if` on the market in the core code. A difference is configuration or one strategy class per market. | Every country `if` makes the next country harder, and a fix for one breaks another. |
| NFR-11 | **Configuration is dated and audited:** a rule that changes while the system runs (a limit) is a new row with a start date, never an update. A file setting (a currency list) changes by a reviewed commit and is audited at start (BR-12.13). Every change writes an audit event (FR-13). | "Which limit applied on 3 March?" must have an answer. |
| NFR-12 | **Retention per market:** audit records are kept for the time the market requires, and no longer than the law allows for personal data. | AML and privacy rules pull in two directions. Each market profile fixes the time. |
| NFR-13 | **Speed targets** at the planned size and the peak load of §9.2.1, measured inside the service: get a balance p95 ≤ 50 ms, a statement page p95 ≤ 100 ms (page 500 as fast as page 1, also for an account with millions of postings), get an entry p95 ≤ 50 ms, post an entry p95 ≤ 200 ms at 200 entries per second. | The app calls the ledger every time a customer opens it. A slow ledger makes the whole bank feel slow. |
| NFR-14 | **No query reads a whole big table** while customers use the bank. Every query has a planned index (§9.2.3), and its plan is shown with `EXPLAIN ANALYZE` on realistic data before it is merged (§9.2.4). | A full read of `posting` gets slower every day. It is invisible with 100 rows and fatal with a billion. |
| NFR-15 | **Money decisions read the main database only.** The overdraft check, the balance shown to the customer and the idempotency check never read a replica. Heavy reads that may be a moment old (FR-9, reports) read a replica (§9.2.6). | A replica is a little behind. A balance that is one second old can let money be spent twice. |
| NFR-16 | **Growth is planned:** every table that grows forever has a rule for size: kept forever and partitioned (`posting`, `journal_entry`), or deleted after a fixed time (`idempotency_key`, A3). | A bank never deletes its history, so the database only grows. Without a plan, it gets slower and more expensive every month. |

### 9.2 Size and speed

> [!tip] 💡 In plain words
> A query that is fast with 100 rows can be terribly slow with a billion. The database is like a library: with ten books you look at every shelf, with ten million you need the catalogue. An **index** is that catalogue. This section says how big the ledger will get, how fast it must be, and which catalogue every question needs.

#### 9.2.1 The planning numbers (one market, year 3)

These are planning numbers, not measurements (A9). They decide the design.

| What | Number | Where it comes from |
|---|---|---|
| Customers | 1,000,000 | Business plan for one market, year 3 |
| Ledger accounts | about 3,000,000 | About 3 per customer (`AVAILABLE`, `HELD`, sometimes a second currency), plus a few hundred bank accounts |
| Entries | about 30,000,000 per month, 1,000,000 per day | About 30 money movements per customer per month |
| Postings | about 90,000,000 per month, **over 1 billion per year** | About 3 postings per entry (example 2). The biggest table in the bank |
| Peak writes | about 120 entries per second; design for **200** | Salary day, 9 to 10 in the morning: about 10 times the average |
| Balance reads | about 5,000,000 per day, peak about 500 per second | About 5 app openings per customer per day |
| Statement reads | about 1,000,000 per day, peak about 100 per second | Most read only page 1 |
| Idempotency keys | about 30,000,000 per month | One per entry. Each keeps the first answer, about 1 KB, so about 30 GB per month |
| Biggest single account | millions of postings | `BANK:INCOME:FEES:PLN` gets one posting per paid fee, every day, forever |

#### 9.2.2 What this means

- **`posting` decides everything.** A billion rows a year means: every query on it must use an index, and the table needs a plan for growth (§9.2.6).
- **Customer accounts are small, bank accounts are huge.** A customer has a few hundred postings a year. `BANK:INCOME:FEES:PLN` has millions. The statement must be fast for both (NFR-13).
- **Writes are spread, except on bank accounts.** 200 entries per second on a million different customers is easy. 200 entries per second that all lock the same fee account is a queue (§9.2.5).
- **Idempotency keys are big and only needed for a short time.** A retry comes seconds or minutes later, never months later (A3).

#### 9.2.3 Every query and its index

Each query the service runs is listed here with the index it needs. A new query is added here **before** it is coded.

| Query (in words) | FR | Table | Index | Status |
|---|---|---|---|---|
| Find an account by `code` (create, get, lock for an entry) | FR-1, FR-2, FR-5 | `account` | unique `code` | ✅ V1 (`UNIQUE` creates the index) |
| Find a key, save a key | FR-2, FR-4 | `idempotency_key` | primary key `idempotency_key` | ✅ V4 |
| Statement page: one account's postings, newest first, older than the cursor, optional dates | FR-6 | `posting` | `(account_id, created_at, position)` | New migration, with FR-6 |
| All postings of one entry | FR-4, FR-7 | `posting` | `(journal_entry_id)` | New migration, with FR-7 |
| Entries by business reference | FR-7 | `journal_entry` | `(reference)` | New migration, with FR-7 |
| "Reversed by": the entry whose `reversed_entry_id` is this one | FR-4, FR-7 | `journal_entry` | **unique** `(reversed_entry_id)` | New migration, with FR-4. Also enforces BR-4.3 |
| Keys older than the retention time | A3 | `idempotency_key` | `(created_at)` | Phase 2, with the clean-up job. The column `created_at` is added in Phase 1 |
| Sum of all postings per account | FR-9 | `posting` | none: it reads everything **on purpose**, on a replica | Phase 2 |

> [!warning] ⚠️ Trap: a foreign key is not an index
> `posting.account_id` and `posting.journal_entry_id` point to other tables (foreign keys). Many developers think PostgreSQL then indexes them automatically. **It does not.** Without the indexes above, "all postings of one entry" reads the whole `posting` table. The statement index starts with `account_id`, so it also serves every search by `account_id` alone.

> [!tip] 💡 Why these indexes and no more
> Every index makes reads faster and **writes slower**: each new posting must also be added to every index of `posting`. So an index is added only for a query that exists. `posting` gets two indexes, not five.

#### 9.2.4 How speed is proven

1. **Realistic data.** A script fills a local database with lab data: 1,000,000 accounts, 10,000,000 postings in balanced entries, and one bank account with 1,000,000 postings (the worst case for the statement). The full year-3 size does not fit on a laptop. The lab is big enough that a missing index hurts.
2. **The plan.** Each new query is run with `EXPLAIN ANALYZE`. The plan must show an index (`Index Scan`, `Index Only Scan`), not a full read of a big table (`Seq Scan`), and the time must fit NFR-13.
3. **The proof goes into the pull request:** the query, its plan and its time on lab data.
4. **What is slow in real use:** PostgreSQL's `pg_stat_statements` counts the total time of every query. The top of that list is what to improve next. It is switched on in every environment.
5. **Incident drills.** The team learns the real failures on purpose before production does: build the slow version on lab data, put load on it, watch it fail, investigate, fix, prove, and write a postmortem (`docs/postmortems/`). Drill 1: the foreign-key trap (FR-7). Drill 2: one slow query takes the whole service down (FR-6). Drill 3: payments queue behind a hot account (FR-2). Drill 4: the nightly check slows payments down (FR-9).

#### 9.2.5 Hot accounts

Almost every entry touches one or two bank accounts: a fee (`BANK:INCOME:FEES:PLN`) or the money from outside (`BANK:SETTLEMENT:PLN`). Each entry locks its accounts (§8.4.4). So all those entries wait in **one queue** for one row, however fast the database is.

- **First, keep locks short** (§8.4.4): nothing slow happens while a row is locked.
- **Then measure:** the concurrency test (AC-2.13) also reports how long entries wait for the lock of the fee account at 200 entries per second.
- **Only if the wait breaks NFR-13: split the account.** `BANK:INCOME:FEES:PLN` becomes a group of, for example, 8 accounts (`BANK:INCOME:FEES:PLN:01` to `:08`). 8 queues instead of 1.
  - The caller still sends `BANK:INCOME:FEES:PLN`. The ledger books the line on one of the 8, chosen from the entry id. Callers never know about the split.
  - The balance of `BANK:INCOME:FEES:PLN` (FR-5) is the **sum** of the 8. Reports and FR-9 add them up too.
  - This is a change request for the ledger (a new rule in FR-1 and FR-2), decided only after the measurement.
- **Customer accounts are never split.** The overdraft check (BR-2.9) needs one balance in one row.

#### 9.2.6 Growth: replica, retention, partitions

- **Read replica (Phase 2).** FR-9 and later reports read every posting. They run on a read-only copy of the database, so payments never wait for them. Money decisions never read the replica (NFR-15).
- **Idempotency keys are deleted after their time (Phase 2).** A key is kept for 35 days (A3). A job deletes older keys every night, in small batches, so it never locks the table for long.
- **History is kept forever and stored in pieces (Phase 3).** `posting` and `journal_entry` are never deleted (G2). When `posting` reaches about 100 million rows, both are **partitioned** by month. A statement for this month reads one piece. Old months can move to cheaper storage.
- **No cache in front of the ledger.** A balance is never cached (§8.4.2). If the app opens too often, the fix is in the app or in `account-service`, never a second copy of the balance (G4).

---

## 10. Scope, assumptions and open points

### 10.1 Out of scope (for now)

- Customers, names and IBANs (`customer-service`, `account-service`)
- Login and security (Keycloak, later). In Phase 1, the API is open on localhost.
- Currency exchange (FX) between accounts
- Interest, loans and overdraft products (a credit line). A balance below 0 from BR-8.9 is a debt to collect, not an overdraft product.
- Cards: the ledger side is decided (FR-8, Phase 2); the card side is planned as epic E7 (proposal): see `docs/discussions/2026-12-18-cards-and-card-processors.md`.
- Closing an account
- Kafka (FR-10 waits for T33)
- The compliance, KYC and reporting services and the gateway. They are planned (epic E6, §1.5). The ledger works without them.
- Moving a customer from one market to another (CR-3)
- A cache for balances or statements (never for balances, §9.2.6)
- Partitioning (Phase 3, §9.2.6)

### 10.2 Assumptions

- **A1** Phase 1 runs locally; the callers are tests and the Postman collection.
- **A2** One currency per ledger account. A customer with PLN and EUR has two bank accounts, each with its own ledger accounts.
- **A3** Idempotency keys are kept for **35 days**, then deleted (Phase 2 job, §9.2.6). A caller retries within minutes. After 30 days it never sends the same request again: it looks with `GET` (FR-7) instead. In Phase 1 nothing is deleted yet, but each key already stores its `created_at`.
- **A4** The bank's own accounts (`BANK:...`) are created once at setup, e.g. by a database migration or a setup call.
- **A5** One market has one cell, and one cell has one ledger database.
- **A6** The home market of a customer is set once, at sign-up, from the country of residence that KYC has verified. After that it comes only from the market directory, never from a request. The ledger does not store it.
- **A7** The supported currencies of a market are a short, reviewed list, read from the market profile.
- **A8** A transfer between two cells uses one currency (BR-12.12).
- **A9** The size and speed planning numbers in §9.2.1 come from the business plan (one market, year 3). The owner confirms them. If they change, §9.2 is checked again.

### 10.3 Open points (to decide later)

- Back-dating: should there be a limit on how old an effective date can be? (Comes with month-end closing.)
- Business types for holds (FR-8): names to be fixed in Phase 2.
- Which markets come first, and which regions host their cells.
- How often the inter-cell positions are settled, and whether they are netted (CR-4).
- The retention time of each market (BR-13.4).
- Where the audit archive lives locally (an object store with a lock) and how it is checked.
- The real planning numbers of the first market (A9).
- The number of sub-accounts for a hot account, if the measurement shows that a split is needed (§9.2.5).

### 10.4 Future change requests (parked)

| ID | Idea | Status |
|---|---|---|
| CR-1 | **Overdraft for customers:** let a customer go below 0 up to an agreed limit (today BR-1.7 and BR-2.9 forbid it). Practise it as a real change request: the business asks for it, the team holds a refinement session (user story, acceptance criteria, impact on FR-1, FR-2, FR-4, FR-5, FR-9), then this FRD and the code change. | Parked; after Phase 1 |
| CR-2 | **Currency exchange (FX):** transfers and accounts in different currencies, with a rate and a fee. Today FX is out of scope, and a cross-cell transfer has one currency (BR-12.12). | Parked |
| CR-3 | **A customer moves to another market:** their data and balances move from one cell to another. | Parked |
| CR-4 | **Settlement and netting between cells:** how the inter-cell positions are paid and how often. | Parked |

---

## 11. Acceptance criteria for Phase 1 (definition of done)

Phase 1 is **done** when:

1. ☐ FR-1 to FR-7 work through the API, and every AC-1.x to AC-7.x passes as an automated test.
2. ☐ Examples 1–3 (§5) run as one integration test and give exactly the balances in the §5 table.
3. ☐ An unbalanced entry, a wrong currency and an overdraft are each rejected, with nothing saved.
4. ☐ Sending the same entry twice with the same key moves money **once**.
5. ☐ 100 parallel transfers between two accounts end with the correct total, every run (T15).
6. ☐ The app's database user can't UPDATE or DELETE entries or postings.
7. ☐ Every design choice is explained in an ADR (ADR-002: ledger design, T24).
8. ☐ The list of supported currencies is read from configuration, and `XXX`, `XAU` and `XYZ` are rejected (BR-1.4, AC-1.8).
9. ☐ Every Phase 1 query in §9.2.3 shows its index in `EXPLAIN ANALYZE` on lab data, and meets NFR-13 (§9.2.4).

---

## 12. Questions to think about before coding

These are design decisions only the owner can make. Write the answers in your notes; Claude reviews them.

1. Which tables do you need, and what goes in each? (Draw them first, on paper.)
2. How do you stop two parallel requests from both passing the overdraft check? (Read about `SELECT ... FOR UPDATE` and optimistic locking.)
3. Where do you store the idempotency key, and what makes it unique?
4. How do you make the database itself refuse UPDATE and DELETE?
5. JPA or plain SQL (jOOQ or `JdbcClient`) for this service? Why? (T17)
6. Where does the list of supported currencies live, and what must happen to accounts that already use a currency that is removed from the list?
7. Why must a transfer between two markets never be one database transaction? What does the caller do when the second cell says "no", and what does it do when the second cell only times out? Why are these two cases different?
8. For each query in §9.2.3: why does it need exactly that index, with the columns in exactly that order? What would happen without it, with a billion postings?

---

## 13. Where to start development (your roadmap)

**Development starts on paper, not in code.** A ledger built on a wrong model has to be rebuilt later, so a few small steps come first. Do them in this order and tick each box when done.

1. ☐ **Check your understanding:** work out the reversal of example 2 (§5) with the recipe in FR-4. Tell Claude the 3 lines. This proves you can read entries.
2. ☐ **Answer the design questions in §12** in your notes. Claude reviews. These answers are your data model: which tables you'll have and how they connect.
3. ☐ **Design the API from §8:** URLs plus request and response fields. Claude reviews, then builds the public Postman mock from it. The same collection later becomes the test suite for the real service, with one request per AC.
4. ☐ **Generate the project:**
   - First add Maven's `target/` to `.gitignore`.
   - start.spring.io: Maven, newest 4.1.x, Group `com.nostro`, Artifact `ledger-service`, Package `com.nostro.ledger`, Java 25, no dependencies yet.
   - Unzip into `~/nostro/ledger-service/`. Commit with a descriptive message.
5. ☐ **First feature: FR-1 (create a ledger account).** It's the smallest, and every other FR needs accounts. Write a test for each AC-1.x first, then the code.
6. ☐ **Then FR-2 to FR-7, one at a time**, in FR order. Each FR ends with its ACs green, and each new query is proven on the lab data (§9.2.4). Ask for a review before starting the next one.
7. ☐ **Phase 1 is done** when every box in §11 is ticked.
8. ☐ **After Phase 1:** the market parts (FR-12, FR-13, §1.5) are built as epic E6. Read `docs/discussions/2026-12-13-multi-market-design.md` first.
9. ☐ **Cards:** the ledger side is decided (FR-8 holds, BR-8.9); the card side (card processors in Pismo style, ISO 8583, PCI DSS) is a proposal, epic E7, built after the holds of FR-8. Read `docs/discussions/2026-12-18-cards-and-card-processors.md` first; its §11 says what comes in which phase.

> [!tip] 💡 In plain words
> **Think → design → build.** Steps 1–3 are thinking and design (no code), step 4 sets up the empty project, and steps 5–7 are the real coding, one FR at a time. If you're ever unsure what to do next, come back here and find the first empty box.

---

## 14. Change history

| Version | Date | Change |
|---|---|---|
| 2.3 | 2026-12-18 | **FR-8 rewritten for Phase 2** with the owner's decisions of 2026-12-18 (cards discussion `docs/discussions/2026-12-18-cards-and-card-processors.md`, D1 and D2): two pots **and a list of holds** (one record per payment); four moves (place, capture in parts or more than held, release, expire); BR-8.1 to BR-8.12 and AC-8.1 to AC-8.12; **the only exception to BR-2.9**: money the bank can't refuse (BR-8.9), a debt and not an overdraft product (BR-8.10); hold steps are not statement lines (BR-8.11, BR-6.6). Also: §2 note on negative balances, glossary (book balance, capture, force post, hold), §3 `card-service` as a Phase 2 caller, §4.3 diagram, a note in BR-2.9, FR-10 BR-10.5 (`AccountBelowZero`), §10.1, §13 step 9. No Phase 1 behaviour changes. |
| 2.2 | 2026-12-17 | **Size and speed** planned for the whole service (owner's request: query optimization across Nostro, as real requirements). New goal G8, two incident rows in §1.3, glossary terms (hot account, index, p95, partition, query plan, read replica). §9 split into §9.1 and the new §9.2: planning numbers (A9), every query and its index, how speed is proven on lab data, hot accounts, growth (replica, retention, partitions). NFR-13 to NFR-16. Incident drills 1 to 4 (§9.2.4) with postmortems. §8.4.3: the open points about the tables are decided (`position`, a copy of `created_at`, `balance_after`, one index). §8.4.4: keep locks short. §8.4.5: unique index on `reversed_entry_id` enforces BR-4.3. FR-9 runs on a replica. A3: keys kept 35 days. §10.1, §10.3, §11 item 9, §12 question 8, §13 step 6. |
| 2.1 | 2026-12-15 | §8.3: `NOS1001` now has one `details` item instead of `[]` (owner's decision during NST-23). New body violations `UNREADABLE` (target `body`) and `WRONG_TYPE` (target `body:` + field path), both `NOS`, with fixed messages. The parser's text is never sent. Reason: the code alone did not say which field was wrong; good public APIs name the field, never the value. `NOS1002` (405) now sends the `Allow` header, as the HTTP standard requires (RFC 9110). |
| 2.0 | 2026-12-13 | Nostro is now designed for **several markets** (owner's decision, discussion of 2026-12-13). New §1.5 (markets and cells), goals G6 and G7, two incident rows in §1.3, §2.8 (supported currencies), glossary terms, §3 (new actors), §4.4 (diagram of cells), Example 7 (transfer between two markets), FR-12 (one ledger per market), FR-13 (audit trail with a hash chain), changes in FR-1 (BR-1.4: the currency must be on the market's list, AC-1.8), FR-9 (audit chain check), FR-10 (BR-10.4: `marketCode` in events), §7, §8.2 (no market in a request), §8.3 (`LDG1001` text), NFR-9 to NFR-12, §10 (scope, assumptions A5 to A8, open points, CR-2 to CR-4), §11 (item 8), §12 (questions 6 and 7), §13 (step 8). The ledger itself stays market-agnostic. Review the same day: the market's currency list controls new accounts only (BR-1.4, BR-2.3); `BANK:INTERCELL` in the code convention; a market directory and the sign-up rule for the home market (A6); compliance runs in each cell; cross-cell rules BR-12.8 to BR-12.11 (undo only on a final "no", never on a timeout; keys derived from the transfer id; minimum data across cells; mirrored positions); AC-12.3 changed, AC-12.6 and AC-12.7 new; NFR-11 and question 7 made clearer. |
| 1.9 | 2026-11-22 | §8.3, `LDG2003`: `details` has one item for each difference. If type and currency both differ, there are two items, `TYPE_DIFFERS` first, then `CURRENCY_DIFFERS` (owner's decision, NST-10). This replaces the "type wins, one item" rule of v1.8 and matches the `NOS1000` rule that `details` lists every problem. |
| 1.8 | 2026-11-22 | §8.3: the top-level `message` is **removed** from `error` (four fields inside `error`: `status`, `code`, `category`, `details`). Reason (owner's decision, NST-10): the same text was written twice, in `error` and in `details`; `code` and `details` say everything; removing a field is cheap now and breaking later (§8.5). Examples and the content rules were changed. `LDG2003`: one `details` item only; if type and currency both differ, `TYPE_DIFFERS` wins (the type is checked first). |
| 1.7 | 2026-11-15 | §8.3: new field violation `NOT_ONE_OF` with the text `The value must be one of: [{values}].`, the values in square brackets (owner's decision, NST-8). It is used for short, closed lists such as the account type (`ASSET`, `LIABILITY`, `EQUITY`, `INCOME`, `EXPENSE`); `{values}` is filled from our own list, never from the caller's input. `UNKNOWN_VALUE` stays for long lists, such as the ISO 4217 currencies. Type `SAVINGS` (AC-1.5) now gives `NOT_ONE_OF`; currency `XYZ` (AC-1.4) gives `UNKNOWN_VALUE`. |
| 1.6 | 2026-11-15 | §8.3: new list "The violation list and its messages": every `violation` now has one fixed `message`, the same in all services (owner's decision, raised in NST-8: a message is a business decision, not a developer's choice). Two new field violations: `TOO_LONG` (code over 100 characters, BR-1.1) and `INVALID_COMBINATION` (BR-1.7). Example messages in the `details` sample were changed to the fixed texts. Rule for one field with several broken rules: one item, first of `REQUIRED`, `TOO_LONG`, `INVALID_FORMAT`. |
| 1.5 | 2026-11-07 | §8.4.1: new table of the fields in the `201`/`200` answer (all seven always present, JSON names, types, examples); added for NST-9 |
| 1.4 | 2026-11-06 | §8.3: `status` inside `error` is text, not a number (owner's decision); the `rule` field is **removed** from the error (five fields inside `error`: `status`, `code`, `category`, `message`, `details`); the `details` field `reason` is renamed **`violation`** (the reversal `reason` the caller sends is not changed); error codes are now numbers (`LDG2001` style, three letters for the owner, four digits, first digit = category); `NOS` codes are common to all Nostro services; four new common codes for problems before the controller (`NOS1001` broken body, `NOS1002` wrong method, `NOS1003` unsupported media type, `NOS3001` unknown URL); every old named code was replaced in the whole document; the names stay in the §8.3 table. |
| 0.1 | 2026-10-15 | First version: FR-1 to FR-11, diagrams, design questions |
| 0.2 | 2026-10-18 | 💡 *Easy reading* boxes added |
| 0.3 | 2026-10-19 | FR-4 reversal box rewritten; roadmap added |
| 1.3 | 2026-11-01 | §8.1: URLs, methods and callers for the six endpoints; new §8.4: for each endpoint the business idea, the technical idea, an example, a diagram, and the design points the current tables leave open (statement ordering and running balance, "reversed only once"); a **Responses** table for every endpoint; §8.3: **one standard error shape** (`traceId` and `timestamp` outside; `status`, `code`, `category`, `message`, `rule` and `details` inside; four categories), the `details` content for every code, new codes `INTERNAL_ERROR` and `SERVICE_UNAVAILABLE`, and a table of what the caller does when the ledger doesn't process a request; a numbered step-by-step diagram for `POST /accounts`; new §8.5 on how the API and the tables change over time without breaking callers (safe and breaking changes, three rules for fields, expand and contract, the team's change process) |
| 1.2 | 2026-10-19 | §2.4: two-sided picture explaining the normal side; §2.5: the formula explained word by word; §1.4: answer to the account-service exercise |
| 1.1 | 2026-10-19 | §2.5: worked balance example (customer A, settlement account) and how the stored balance works |
| 1.0 | 2026-10-19 | Full rewrite for all readers: reading guide (§0), business context and goals (§1), banking basics from zero (§2), scenarios incl. retry and parallel cases (§5), every FR with business rules and Given/When/Then acceptance criteria, error codes with HTTP status and caller action (§8.3), new codes `ACCOUNT_CODE_CONFLICT`, `ENTRY_NOT_FOUND`, `REVERSAL_NOT_ALLOWED`, assumptions and open points (§10). Sections renumbered: design questions now §12, roadmap §13. |
