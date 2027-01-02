# Nostro — Learning Tasks

> **Mentee:** Java developer, 2.5 years of experience · **Goal:** build Nostro solo and learn fintech system design along the way.
> **Blueprint:** `Nostro-Architecture-Blueprint.md` · web version: https://claude.ai/artifact/MXJvfjXYnMjyRSL2VxYSxK
> **Constraint:** free resources only.

## How to use this file

- Do the tasks **in order**. Each one builds on the one before it.
- Tick the box when the **Done when** criteria are met, not when you've "mostly" finished.
- Tasks marked 🔍 **Review** mean: send me the deliverable before moving on. I review it as I would a colleague's work.
- If you're stuck for more than about 2 hours, ask for a **hint**, not the answer.
- Keep `LEARNINGS.md` in your repo and add one entry per week: what you learned, what surprised you, what you'd do differently.
- **Your notes space:** every task has a **📝 My understanding** section. Write your notes, answers, questions and links to your files (e.g. `docs/glossary.md`) there. Replace the placeholder line; don't worry about formatting.
- **Asking for a review:** ping me with **"review T05"** (or several: "review T05, T06"). I'll read your section and write feedback in **🧑‍🏫 Mentor review**: what's right, what's missing, and a follow-up question if needed. I never edit your section.
- A task is only ticked ☑ after the review, if it has one.

### Two tracks, one schedule
- **T-tasks** (Stages 0–5, plus the optional Stage 6) build Nostro: domain → design → features → deployment.
- **D-tasks** (Track D, at the bottom of this file) rebuild your **developer craft** after your year-long break: toolchain, build, Spring Boot internals, configuration, APIs, testing, logging, debugging, Docker, databases, Git/CI, security, resilience.
- Each D-task says **"Do before Txx"**. That's its deadline: you'll need that skill for that T-task. Stage 0–1 is mostly reading, so use those evenings for D01–D02.

### No copy-paste code: the hint ladder
I won't hand you finished code. When you're stuck, ask for a hint and say which level you want:
1. **Concept:** which idea or mechanism you're missing.
2. **Where to look:** the exact docs section, class name or annotation to read.
3. **Shape:** pseudo-code or the structure of a solution, with no working code.
4. **Answer:** only after you've tried 1–3 and shown me your attempt. Then you have to explain it back to me.

Every D-task has **self-check questions**. Answer them in 📝 My understanding. That's how I know you understand it, not just that it compiles.

**Progress:** Stage 0 ☐ · Stage 1 ☐ · Stage 2 ☐ · Stage 3 ☐ · Stage 4 ☐ · Stage 5 ☐ · Track D ☐

---

## Stage 0 — Understand the domain (week 1)

*Goal: understand how money and payments work before writing any code.*

### ☑ T01. Learn double-entry accounting for developers
- **Read:** Modern Treasury, *"Accounting for Developers"*, parts 1–3.
- **Read:** Square Engineering blog, *"Books: an immutable double-entry accounting database service"*.
- **Done when:** you can explain, without notes, why a customer's deposit is a **liability** for the bank and why every entry has two sides.

#### 📝 My understanding

double-entry accounting simply a mechanism where the fund where it is came form and went to is stored in different entry. An Account can have many entries and a transaction have to has at least 2 entries. The sum of money belongs to same transaction's id is always 0.
It helps better auditing to store each entry, in comparision with storing only the balance. it helps better traceibilty when a balanace incosistency happens 
And every state, like payment, pending , payout are state chanange is state machine.A Debit account; Money comes in makes it go up. Credit: A place where money comes from , It is a counter that records how much money comes from that resource.
Liabilty - you give 100 $ to the bank, you have 100$ asset in the bank and 100$ is the liabilty for the bank.100$ liability since bank must pay it back whenever you ask.
A customer deposits 100 PLN in cash. Which two accounts change, and which side (debit or credit) does each entry go on? - Cash (asset) +100 debit, Customer deposit(liabilty) -100 credit

#### 🧑‍🏫 Mentor review

**Review 1 — 2026-10-10 — not passed yet (about halfway)**

**What's right**

- A transaction records where money came from and where it went. That's the core idea.
- The amounts inside one transaction cancel out. In a signed model they sum to 0; in accounting words, total debits equal total credits.
- Keeping every entry instead of only a balance gives you an audit trail, and lets you find the cause when a balance looks wrong. A balance is then something you calculate from entries, not something you store and trust.

**What to fix**

- **The terms are swapped.** You wrote "an entry has at least 2 transactions". It's the other way round: one **transaction** has at least two **entries**, and each entry belongs to exactly one **account**. An account collects many entries over time.
- **The state-machine sentence belongs elsewhere.** Payment states (pending, paid out) are a real and important idea, but they describe a payment's lifecycle (T02), not double-entry. In the ledger, a state change shows up as a new transaction.

**What's missing**

- **The first "done when" question isn't answered:** why is a customer's deposit a *liability* for the bank? This is the main point of T01.
- **Debit and credit** don't appear. You need to say what each does to an asset account and to a liability account.

**Hint 1 (concept) for the liability question:** when a customer puts 100 PLN into the bank, ask two things. Whose money is it? What must the bank do the moment the customer asks for it?

**Follow-up questions (answer below your current text, without notes)**

1. A customer deposits 100 PLN in cash. Which two accounts change, which one is an asset, which one is a liability, and which side (debit or credit) does each entry go on?
2. In one sentence: why can't a correct ledger ever have a transaction with only one entry?

Send `review T01` again when you've added your answers.

**Review 2 — 2026-10-10 — closer, not passed yet**

**What's new and right**

- **The mirror view of the deposit:** the same 100 is the customer's asset and the bank's liability. That's the right picture.
- **"Credit is where money comes from":** this is the sources-and-uses idea from the Modern Treasury article, and it's a good way to think about it.

**Still to fix**

- **Liability: you said *what*, not *why*.** "100 is the liability for the bank" states the fact. Add the reason in one sentence: what does the bank have to do with that 100, and when?
- **Debit and credit are sides of an entry, not kinds of account.** "A debit account" isn't a thing. Every entry is either a debit or a credit, and what it does depends on the account type: one type goes up with a debit, the other goes up with a credit. Say which is which for an asset and for a liability.
- **The swapped terms are still there** ("entry at least has to 2 transactions"). Correct that sentence.
- **Follow-up questions 1 and 2 above are not answered yet.** Question 1 is the one that proves you understand: name the two accounts for the 100 deposit and put each entry on its side.

Four small additions and this passes. Send `review T01` when they're in.

**Review 3 — 2026-10-10 — passed ☑**

Both "done when" points are met.

- **Liability:** "the bank must pay it back whenever you ask" is the reason. Correct.
- **The deposit as two entries:** Cash (asset) debit 100, Customer deposit (liability) credit 100. Right accounts, right sides.
- **Terms:** "a transaction has at least 2 entries" is now correct.
- **Two sides:** your first sentence covers it: money always comes from somewhere and goes somewhere, so one entry alone can't describe a movement.

**Two things to carry forward (no rewrite needed)**

- **The "−100" on the liability is a sign convention, not a decrease.** In a signed ledger, debits are positive and credits negative, so the transaction sums to 0. But the customer's balance went **up** by 100: a credit *increases* a liability, a debit *increases* an asset. You'll need this distinction when you design the ledger tables in T24 and T25.
- **Say "a debit entry", not "a debit account".** Debit and credit are the two sides of an entry. Accounts are assets, liabilities, and so on.

**Check yourself before T02 (no need to write it down):** the customer withdraws 30 PLN in cash. Which two entries, and on which sides?

### ☐ T02. Learn the payment lifecycle
- **Learn:** the ISO 20022 flow `pain.001` → `pacs.008` → `pacs.002` → `camt.053`, plus `pacs.004` (return).
- **Learn:** SEPA SCT vs SEPA Instant; clearing vs settlement; what a sponsor bank is.
- **Read, in this order** (all free):
  1. Clearing vs settlement: Modern Treasury, [*The Difference Between Settlement and Clearing*](https://www.moderntreasury.com/journal/difference-between-settlement-and-clearing). Its examples are US ones (Fedwire); the two ideas are the same in Europe.
  2. The messages: Citi, [*ISO 20022 Mini Series and Reference Guide, Part 2*](https://www.citibank.com/tts/sa/flippingbook/2021/ISO-20022-Citi-Mini-Series-and-Reference-Guide-Part-2/4/). Read only the pages on `pain.001`, `pacs.008`, `pacs.002`, `pacs.004` and `camt.053`.
  3. SEPA SCT: European Payments Council, [SEPA Credit Transfer](https://www.europeanpaymentscouncil.eu/what-we-do/sepa-credit-transfer). The scheme owner's own page; the rulebook is linked there, and you don't need to read it.
  4. SEPA Instant: European Payments Council, [SEPA Instant Credit Transfer](https://www.europeanpaymentscouncil.eu/what-we-do/sepa-instant-credit-transfer), then ECB, [*What is TIPS?*](https://www.ecb.europa.eu/paym/target/tips/html/index.en.html) for where instant payments settle.
  5. Sponsor bank: Mambu, [*When does direct SEPA participation make sense for non-bank PSPs?*](https://mambu.com/en/insights/articles/direct-sepa-participation-non-bank-psps). Look for the difference between a direct and an indirect participant.
- **Refer to, don't read through:** the official [ISO 20022 message definitions](https://www.iso20022.org/iso-20022-message-definitions) (the catalogue of every message), and blueprint §7.1, §7.2 and §7.5 for how Nostro uses these messages. Open the blueprint only after your own drawing is done.
- **Done when:** you can draw the flow between customer, Nostro, the clearing system and the other bank, with the message name on each arrow.
- **Study guide:** see 📖 below: the sources above in plain words, with sample messages and diagrams. It ends with 10 self-check questions; answer them in 📝, together with your drawing.

#### 📖 Study guide: the payment lifecycle, in plain words

> Read it top to bottom once (about 30 minutes), then go to the original sources for anything that feels thin.
> **What is NOT here on purpose:** the full end-to-end drawing. That is T02's "Done when", so it stays your job. This guide gives you the pieces; you put them together.
> Written 2026-10-14. Facts were checked against the sources listed at the bottom.

##### 0. The whole thing in five sentences

1. A customer tells their bank "pay Anna €50" → that request is **`pain.001`**.
2. The bank passes the payment to another bank, through a **clearing system** → that is **`pacs.008`**.
3. Someone answers "accepted" or "rejected" → that is **`pacs.002`**.
4. If the money has to come back later, it travels back as **`pacs.004`**.
5. At the end of the day each bank tells its customer what happened on the account → **`camt.053`**.

Everything below just explains these five sentences.

##### 1. Decoding the names (this removes half the fear)

An ISO 20022 message name is `area.number.variant.version`, e.g. `pacs.008.001.08`.

| Prefix | Stands for | Who talks to whom | Memory hook |
|---|---|---|---|
| `pain` | **pa**yment **in**itiation | customer → their bank | the customer's "pain": I want to pay |
| `pacs` | **pa**yments **c**learing and **s**ettlement | bank ↔ clearing system ↔ bank | banks among themselves |
| `camt` | **ca**sh **m**anagemen**t** | bank → customer (reports, statements) | "here is what happened" |

So the prefix alone tells you **which part of the journey** you are in. `pain` = the edge where the customer is, `pacs` = the middle between banks, `camt` = reporting back.

Only the first two numbers matter in conversation: people say "pacs.008", not "pacs.008.001.08". The last parts are variant and version.

##### 2. Clearing vs settlement

These two words are where most articles get confusing. Here is the plain version.

- **Clearing** = *agreeing what is owed.* Messages are exchanged, checked and counted. No money between banks has moved yet.
- **Settlement** = *actually paying what is owed.* Money moves between the banks' accounts at the central bank. After this it is **final**: it can't be undone, only reversed by a new payment.

Modern Treasury puts it as: clearing "determines the commitments of the funds", settlement is how "banks do a final true-up with each other". Clearing is fast; settlement can happen right after it or later.

###### Real-life analogy: a dinner with friends

Three friends pay for things during a trip. At the end you sit down and write who owes whom (**clearing**). Then someone actually sends the money by bank app (**settlement**). Writing the list is not paying.

###### Sample with numbers: why netting is cheap

During one day, three banks send each other customer payments:

| From → To | Total of customer payments |
|---|---|
| Bank A → Bank B | €1,000 |
| Bank B → Bank A | €700 |
| Bank B → Bank C | €500 |
| Bank C → Bank A | €400 |

Without netting, 4 big money movements would happen (€2,600 in total).
The clearing house **nets** them. For each bank: what it receives minus what it sends.

- Bank A: receives 700 + 400, sends 1,000 → **+€100**
- Bank B: receives 1,000, sends 700 + 500 → **−€200**
- Bank C: receives 500, sends 400 → **+€100**

Settlement now only needs: B pays €200, A gets €100, C gets €100. That's **deferred net settlement**, the classic SEPA Credit Transfer model.

The other model is **real-time gross settlement (RTGS)**: every single payment is settled on its own, immediately, in full. More expensive in liquidity, but instant and final. **TIPS** (for instant payments) works like this.

```mermaid
flowchart LR
    subgraph Clearing["Clearing (agree what is owed)"]
        M[Messages exchanged<br/>checked, counted, netted]
    end
    subgraph Settlement["Settlement (pay it, final)"]
        S[Money moves between banks'<br/>accounts at the central bank]
    end
    M --> S
```

###### One trap: SWIFT is neither

SWIFT is a **messaging network**, like a secure postal service between banks. It carries messages to clearing and settlement systems; it doesn't clear or settle anything itself.

##### 3. The five messages, one card each

The samples are **trimmed and made up** (real messages have many more fields), but the field names and codes are real. Characters: **Max** (Nostro customer) pays **Anna** (customer of Bank Berlin) **€50.00**.

###### Card 1: `pain.001` (Customer Credit Transfer Initiation)

- **Who → whom:** the customer (or their app/ERP) → their own bank.
- **Meaning:** "Please pay this person this amount from my account."
- **A neobank twist:** when Max taps "Send" in the Nostro app, the app usually calls Nostro's REST API with JSON, not XML. `pain.001` is what **companies** send to banks (e.g. a salary file with 300 payments). Learn it anyway: Nostro's internal model should carry the same information.

```xml
<CstmrCdtTrfInitn>
  <GrpHdr>                                  <!-- group header: about the whole file -->
    <MsgId>MAX-2026-10-14-001</MsgId>
    <NbOfTxs>1</NbOfTxs>
  </GrpHdr>
  <PmtInf>                                  <!-- one debtor account, one or many payments -->
    <Dbtr><Nm>Max Mustermann</Nm></Dbtr>
    <DbtrAcct><Id><IBAN>DE02100100109307118603</IBAN></Id></DbtrAcct>
    <CdtTrfTxInf>                           <!-- one single payment -->
      <PmtId><EndToEndId>INV-4711</EndToEndId></PmtId>
      <Amt><InstdAmt Ccy="EUR">50.00</InstdAmt></Amt>
      <Cdtr><Nm>Anna Schmidt</Nm></Cdtr>
      <CdtrAcct><Id><IBAN>DE89370400440532013000</IBAN></Id></CdtrAcct>
      <RmtInf><Ustrd>Concert ticket</Ustrd></RmtInf>
    </CdtTrfTxInf>
  </PmtInf>
</CstmrCdtTrfInitn>
```

Three levels to notice: **GrpHdr** (the envelope), **PmtInf** (one paying account), **CdtTrfTxInf** (each single payment). One file can hold many payments.

**`EndToEndId`** is the most important field to remember: the payer sets it, and it **travels unchanged through every message** to the receiver's statement. It's how Anna can see "INV-4711" on her side.

###### Card 2: `pacs.008` (FI to FI Customer Credit Transfer)

- **Who → whom:** payer's bank → clearing system → payee's bank. ("FI" = financial institution.)
- **Meaning:** "Bank to bank: credit this amount to your customer."
- **What changes compared to `pain.001`:** the bank adds **interbank** data: the settlement amount and date, the banks' BICs, and its own transaction id.

```xml
<FIToFICstmrCdtTrf>
  <GrpHdr>
    <MsgId>NOSTRO-20261014-000123</MsgId>
    <NbOfTxs>1</NbOfTxs>
    <SttlmInf><SttlmMtd>CLRG</SttlmMtd></SttlmInf>   <!-- settled through a clearing system -->
  </GrpHdr>
  <CdtTrfTxInf>
    <PmtId>
      <EndToEndId>INV-4711</EndToEndId>          <!-- copied unchanged from pain.001 -->
      <TxId>NOSTRO-TX-98765</TxId>               <!-- the bank's own id -->
    </PmtId>
    <IntrBkSttlmAmt Ccy="EUR">50.00</IntrBkSttlmAmt>
    <IntrBkSttlmDt>2026-10-14</IntrBkSttlmDt>
    <DbtrAgt><FinInstnId><BICFI>NOSTDEB1XXX</BICFI></FinInstnId></DbtrAgt>  <!-- payer's bank -->
    <CdtrAgt><FinInstnId><BICFI>BERLDEB1XXX</BICFI></FinInstnId></CdtrAgt>  <!-- payee's bank -->
    <!-- debtor, creditor, IBANs and remittance info as in pain.001 -->
  </CdtTrfTxInf>
</FIToFICstmrCdtTrf>
```

Vocabulary: **Debtor** = the one who pays (Max). **Creditor** = the one who receives (Anna). **Agent** = a bank. So *DebtorAgent* = Max's bank. Once you know these four words, ISO 20022 becomes readable.

###### Card 3: `pacs.002` (Payment Status Report)

- **Who → whom:** whoever processed the message → the one who sent it. Can happen at several points along the way.
- **Meaning:** "Here is what happened to your message."
- **Status codes you'll meet:**

| Code | Means | Plain words |
|---|---|---|
| `ACTC` | Accepted Technical Validation | "Format is fine, I can read it." |
| `ACCP` | Accepted Customer Profile | "Checks passed, it's accepted." |
| `ACSC` | Accepted Settlement Completed | "Money has moved. Done." |
| `PDNG` | Pending | "Still working on it." |
| `RJCT` | Rejected | "No." Always comes with a reason code. |

Common reject/return **reason codes**: `AC01` (account number wrong), `AC04` (account closed), `AM05` (duplicate), `MS03` (reason not specified).

```xml
<FIToFIPmtStsRpt>
  <OrgnlGrpInfAndSts>
    <OrgnlMsgId>NOSTRO-20261014-000123</OrgnlMsgId>
    <OrgnlMsgNmId>pacs.008.001.08</OrgnlMsgNmId>
  </OrgnlGrpInfAndSts>
  <TxInfAndSts>
    <OrgnlEndToEndId>INV-4711</OrgnlEndToEndId>
    <TxSts>RJCT</TxSts>
    <StsRsnInf><Rsn><Cd>AC04</Cd></Rsn></StsRsnInf>   <!-- Anna's account is closed -->
  </TxInfAndSts>
</FIToFIPmtStsRpt>
```

Notice the `Orgnl...` ("original") fields: a status report always points back at the message it answers. That's how a system matches the answer to the question.

**Key idea: reject vs return.** A **reject** (`pacs.002 RJCT`) happens **before settlement**: no money moved, so nothing needs to come back. After settlement, money has moved and is final, so the only way back is a **new payment in the other direction**. That's the next card.

###### Card 4: `pacs.004` (Payment Return)

- **Who → whom:** payee's bank → clearing system → payer's bank. The **reverse** direction of `pacs.008`.
- **Meaning:** "I received money I can't keep. Here it is back."
- **When:** after settlement. For example, Anna's bank finds the account closed only after the money arrived, or Max asked for a **recall**.

Some SEPA timings (from the scheme rules, as summarised by Mambu):
- The payee's bank can **return** a payment it can't apply (wrong account, closed account…) within a few interbank business days of receiving it.
- The payer can ask for a **recall** within **10 business days** of settlement (duplicate, technical error); for fraud, much longer. The recall request itself is another message (`camt.056`); if the payee's bank agrees, the money comes back as `pacs.004`.
- A recall is a **request**, not an order: the payee's bank may refuse it (e.g. Anna doesn't agree).

```xml
<PmtRtr>
  <TxInf>
    <OrgnlEndToEndId>INV-4711</OrgnlEndToEndId>
    <RtrdIntrBkSttlmAmt Ccy="EUR">50.00</RtrdIntrBkSttlmAmt>
    <RtrRsnInf><Rsn><Cd>AC04</Cd></Rsn></RtrRsnInf>
  </TxInf>
</PmtRtr>
```

**Why this matters for Nostro's ledger (link to T01):** a return is never "delete the old entry". It's a **new** ledger entry that reverses the old one. Same rule as in accounting: you never erase, you correct with a new entry.

###### Card 5: `camt.053` (Bank to Customer Statement)

- **Who → whom:** a bank → its account holder. This can be a customer (a company getting its daily statement) **or a bank** (e.g. the sponsor bank telling Nostro what happened on Nostro's account; see section 5).
- **Meaning:** "Here is your account for the day: opening balance, every booking, closing balance."
- **Siblings:** `camt.052` = intraday report (during the day), `camt.054` = notification about single bookings. `camt.053` is the official **end-of-day** statement.

```xml
<BkToCstmrStmt>
  <Stmt>
    <Acct><Id><IBAN>DE89370400440532013000</IBAN></Id></Acct>  <!-- Anna's account -->
    <Bal><Tp><CdOrPrtry><Cd>OPBD</Cd></CdOrPrtry></Tp>          <!-- opening booked balance -->
         <Amt Ccy="EUR">1200.00</Amt><CdtDbtInd>CRDT</CdtDbtInd></Bal>
    <Ntry>
      <Amt Ccy="EUR">50.00</Amt>
      <CdtDbtInd>CRDT</CdtDbtInd>                                 <!-- money in -->
      <Sts><Cd>BOOK</Cd></Sts>
      <BookgDt><Dt>2026-10-14</Dt></BookgDt>
      <NtryDtls><TxDtls>
        <Refs><EndToEndId>INV-4711</EndToEndId></Refs>           <!-- same id, still here -->
      </TxDtls></NtryDtls>
    </Ntry>
    <Bal><Tp><CdOrPrtry><Cd>CLBD</Cd></CdOrPrtry></Tp>          <!-- closing booked balance -->
         <Amt Ccy="EUR">1250.00</Amt><CdtDbtInd>CRDT</CdtDbtInd></Bal>
  </Stmt>
</BkToCstmrStmt>
```

Look at `CdtDbtInd`: **CRDT/DBIT** is exactly the debit/credit you learned in T01, now in a real banking message.

**Why Nostro cares:** `camt.053` is what you **reconcile** against. Nostro's own ledger says "we sent €50"; the statement from the bank that really holds the money says what was really booked. If the two disagree, something is broken. Reconciliation will be its own task later.

###### The one thing that ties all five cards together

`INV-4711` appeared in **every** message. The `EndToEndId` (and for some schemes the `UETR`, a UUID meant to be unique worldwide) is the thread you pull to follow one payment through the whole chain. When you build Nostro, every payment must keep these ids from the first request to the last statement.

##### 4. SEPA Credit Transfer vs SEPA Instant

SEPA (Single Euro Payments Area) = the EU plus Iceland, Norway, Liechtenstein, Switzerland, Monaco, San Marino and a few more countries, where a **euro** transfer abroad works like a domestic one. The rules are written by the **European Payments Council (EPC)** as "schemes" with rulebooks. Both schemes below use ISO 20022 messages.

| | **SCT** (SEPA Credit Transfer) | **SCT Inst** (SEPA Instant Credit Transfer) |
|---|---|---|
| Speed | Max. **1 business day** (D+1) for electronic transfers | Max. **10 seconds**, end to end |
| Availability | Business days, with **cut-off times** (send late → counts as next day) | **24/7/365**, including holidays |
| Settlement style | Mostly **batches**, net settlement | **One payment at a time**, real-time, often in **TIPS** |
| Amount limit | none in the scheme | the old €100,000 scheme cap was **removed** in the 2025 rulebook (banks may still set their own limits) |
| Final answer | the payer learns of problems later (reject/return) | the payer gets "done" or "rejected" **within seconds** |
| Real-life sample | rent paid on Friday 17:00 arrives on Monday | splitting a restaurant bill on Saturday night, Anna sees it before the bill arrives |

**What changed recently (Instant Payments Regulation, EU 2024/886):**
- Every euro-area bank/PSP must be able to **send and receive** instant payments, and an instant payment may **not cost more** than a normal one.
- **Verification of Payee (VoP)**: before Max sends, his bank checks that the name "Anna Schmidt" matches the IBAN, and warns him if not. Free for the payer, for both SCT and SCT Inst, since 9 October 2025.
- The EPC's 2025 SCT Inst rulebook (in force 5 October 2025) tightened the internal deadlines inside the 10 seconds.

**Plain difference in one line:** SCT is the postal service that delivers tomorrow, SCT Inst is the phone call: you know right away if it worked.

**Why it matters for design:** with SCT, Nostro's payment can sit in "sent, waiting" for a day, so you need clear in-between states. With SCT Inst you need an answer in seconds, 24/7, so you need timeouts and a plan for "we sent it and heard nothing" (that's where the `pacs.002` and status checks come in).

###### Where instant payments settle: TIPS

**TIPS** (TARGET Instant Payment Settlement) is the Eurosystem's platform (ECB + national central banks):
- Settles instant payments **in central bank money**, final and irrevocable, **24/7/365**, in **under 100 milliseconds**.
- Euro, Swedish krona and Danish krone.
- Cost: **€0.002 per payment**, split between sender and receiver. Practically free.
- Access: either you **own a TIPS account** (participant), or you are a **reachable party** that uses a participant's account by contract. Keep this in mind for section 5: it's the same direct/indirect idea.

(Private alternative: **RT1** by EBA CLEARING. For normal SCT, examples of clearing systems are EBA CLEARING's STEP2 and the Bundesbank's SEPA-Clearer.)

##### 5. Sponsor bank: how a non-bank gets into SEPA

###### The problem

Clearing and settlement systems traditionally only let in **credit institutions** (licensed banks with an account at the central bank). A fintech with an **e-money (EMI) or payment institution (PI) licence** wasn't allowed in.

###### The solution: ride on a bank's back

```mermaid
flowchart TB
    subgraph Direct["Direct participant"]
        B1[Bank A] -->|own connection,<br/>own central bank account| CSM1[Clearing system / TIPS]
    end
    subgraph Indirect["Indirect participant"]
        F[Fintech, e.g. Nostro] -->|sends payments through| SB[Sponsor bank]
        SB -->|its own connection| CSM2[Clearing system / TIPS]
    end
```

- **Direct participant:** connects to the clearing system itself and settles on its own central bank account. Full control, full cost (technical connection, liquidity, compliance, 24/7 operations).
- **Indirect participant:** the **sponsor bank** connects, settles and holds the money; the fintech's payments go out under the sponsor's name or a sub-identifier. Faster to start, but you pay fees, depend on the sponsor's uptime and cut-offs, and every outage at the sponsor is your outage.

**Real-life sample:** many European neobanks and payment fintechs launched as indirect participants behind a sponsor bank, and some later moved to direct participation once they were big enough.

**Fun fact you now understand:** a **nostro account** (Italian *nostro* = "ours") is "**our** account held at **another** bank". If Nostro uses a sponsor bank, the account where Nostro's customer money sits at that sponsor *is* Nostro's nostro account. The `camt.053` from the sponsor bank describes that account, and that's what Nostro reconciles against.

###### What changed

The **Instant Payments Regulation** also amended the **Settlement Finality Directive (SFD)**, so payment and e-money institutions may now **participate directly** in designated payment systems. EU countries had to transpose it by **9 April 2025**. The ECB postponed opening **TARGET (T2 and TIPS)** to non-bank PSPs because some countries were late; in May 2025 it expected that to come into force in **October 2025** (Decision ECB/2025/2). Check the ECB's site for the current status if it matters for a decision.

**In one line:** sponsor bank = renting a seat; direct participation = buying your own seat, which non-banks are now allowed to do but it's expensive.

##### 6. Now your turn: the T02 drawing

**Done when:** you can draw the flow between **customer → Nostro → clearing system → other bank**, with the message name on each arrow.

Tips for your drawing (not the drawing itself):
- Draw two versions: the **happy path** and **one problem path** (either a reject or a return; pick which and explain why it's that message).
- Mark on the drawing **where clearing happens** and **where settlement happens**.
- Mark where the **`EndToEndId`** is born.
- Bonus: redraw it once with a **sponsor bank** in the middle. Which arrows change?
- Tool: whatever you like (paper photo, Excalidraw, a Mermaid block in your 📝 section). Only *then* open blueprint §7.1, §7.2 and §7.5 and compare.

##### 7. Self-check questions

Answer these in **T02 → 📝 My understanding**, in your own words, short. Then ping me with `review T02`. I'll check your answers and the drawing together.

1. Max's `pain.001` and the bank's `pacs.008` describe the same €50. Name **two** pieces of information that exist in `pacs.008` but not in `pain.001`, and say why the bank adds them.
2. In the netting sample (section 2), Bank B's customers sent €1,200 that day. Why does Bank B only need €200 at settlement time? What risk does deferred net settlement create that RTGS doesn't have?
3. Anna's account is closed. In which case does Max's money come back with a `pacs.002 RJCT`, and in which case with a `pacs.004`? What decides it?
4. A customer support agent asks: "The customer says they never got the money. Which id should I search for across all our systems?" Answer, and explain why that id and not `MsgId`.
5. It's Saturday 23:00. Max sends €50 to Anna as SCT and as SCT Inst. When does Anna get the money in each case, and when does Max *know* the result?
6. Nostro's ledger says the account at the sponsor bank should hold €10,000. The sponsor's `camt.053` says €9,950. Name two possible reasons. Which message types would you look at to find out?
7. Max's payment was settled, and a minute later he notices he paid the wrong person. Can Nostro just "cancel" it? What actually happens, step by step, in message names?
8. Give one reason Nostro would start with a sponsor bank, and one reason it might later want direct access to TIPS.
9. Is SWIFT a clearing system, a settlement system, or neither? One sentence.
10. (Link to T01) When the `pacs.004` arrives and Max gets €50 back, describe the ledger entry Nostro writes. Debit what, credit what?

##### Sources

- Modern Treasury, [The Difference Between Settlement and Clearing](https://www.moderntreasury.com/journal/difference-between-settlement-and-clearing)
- Citi, [ISO 20022 Mini Series and Reference Guide, Part 2](https://www.citibank.com/tts/sa/flippingbook/2021/ISO-20022-Citi-Mini-Series-and-Reference-Guide-Part-2/4/)
- European Payments Council, [SEPA Credit Transfer](https://www.europeanpaymentscouncil.eu/what-we-do/sepa-credit-transfer) and [SEPA Instant Credit Transfer](https://www.europeanpaymentscouncil.eu/what-we-do/sepa-instant-credit-transfer) (these pages block automated reading; their facts here were cross-checked with the sources below)
- Deutsche Bundesbank, [SEPA Credit Transfer](https://www.bundesbank.de/en/tasks/payment-systems/services/sepa/content/sepa-credit-transfer-626664) (D+1 execution, participating countries, cut-off times)
- ECB, [What is TIPS?](https://www.ecb.europa.eu/paym/target/tips/html/index.en.html)
- ECB, [Non-bank PSP access to TARGET postponed (May 2025)](https://www.ecb.europa.eu/press/intro/news/html/ecb.mipnews250515.en.html)
- Mambu, [When does direct SEPA participation make sense for non-bank PSPs?](https://mambu.com/en/insights/articles/direct-sepa-participation-non-bank-psps) and [EPC 2025 SEPA rulebook updates](https://mambu.com/en/insights/articles/epc-2025-sepa-rulebook-updates)
- Mambu docs, [SEPA credit transfers](https://docs.mambu.com/docs/sepa-credit-transfers/) (return and recall timings)
- ACI Worldwide, [SEPA Instant: what's new in rulebook 2025](https://www.aciworldwide.com/blog/sepa-instant-payments-whats-new-in-rulebook-2025-and-why-it-matters)
- Reference only: [ISO 20022 message definitions](https://www.iso20022.org/iso-20022-message-definitions)

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T02"._

### ☐ T03. Learn the regulations at "one page each" depth
- **Topics:** PSD2 and SCA (the two-factor rule and dynamic linking), KYC, AML (sanctions screening, transaction monitoring), GDPR basics.
- **Done when:** you have one paragraph per topic in your notes saying what it is and what it forces the system to do.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T03"._

### ☐ T04. Read the Nostro PDF selectively
- **Read:** Vision and Scope (p.770), User personas (p.791), User Story Mapping (p.757), Non-functional requirements (p.802), Epic 5 transfer field mapping (pp.808–810).
- **Done when:** you can name the 4 target customer groups and the 5 core feature areas.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T04"._

### ☐ T05. 🔍 Review — Glossary
- **Deliverable:** `docs/glossary.md` with 25–30 terms in your own words (IBAN, BIC, ledger, journal entry, posting, hold, available balance, settlement, clearing, idempotency, SCA, KYC, AML, PEP, `pacs.008`, `pacs.002`, `camt.053`, and so on).
- **Done when:** I've reviewed it and you've fixed the gaps.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T05"._

### ☐ T06. 🔍 Review — "100 PLN to another bank"
- **Deliverable:** `docs/walkthrough-100pln.md`: a half-page, step-by-step description of what happens from the moment a user taps "Send 100 PLN to another bank" until the money arrives. Include what could go wrong at each step.
- **Done when:** I've reviewed it. This tells me exactly where your understanding has gaps.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T06"._

---

## Stage 1 — Think like a designer (week 2)

*Goal: split the system into parts with clear responsibilities, and justify decisions in writing.*

### ☐ T07. Learn domain-driven design (DDD)
- **Read:** *Learning Domain-Driven Design* (Vlad Khononov), chapters 1–4 and 10.
- **Done when:** you can explain bounded context, ubiquitous language, aggregate and context map, with one Nostro example each.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T07"._

### ☐ T08. Learn how transactions really work
- **Read:** *Designing Data-Intensive Applications* (Martin Kleppmann), chapter 7 (Transactions).
- **Done when:** you can explain lost updates, write skew, and which isolation level prevents which anomaly.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T08"._

### ☐ T09. 🔍 Review — Context map
- **Deliverable:** `docs/context-map.png` (or draw.io/Excalidraw file), with boxes for Customer, Accounts, Ledger, Payments, Cards and Notifications, arrows for calls, and dashed arrows for events.
- **Done when:** every arrow has a label (the call or event name) and I've reviewed it.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T09"._

### ☐ T10. 🔍 Review — First ADR
- **Deliverable:** `docs/adr/ADR-001-modular-monolith.md` using the template *Context → Decision → Alternatives considered → Consequences → Status*.
- **Done when:** it argues the decision in your own words, including at least one downside you accept.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T10"._

### ☐ T11. Set up the repository
- **Do:** create a Git repo with `docs/`, `LEARNINGS.md`, a `README.md`, `.gitignore` and `.editorconfig`, and move your Stage 0–1 documents into it.
- **Done when:** the repo is pushed and the first `LEARNINGS.md` entry is written.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T11"._

---

## Stage 2 — Java skills that matter in fintech (weeks 3–4)

*Goal: close the specific gaps that cause bugs in banking backends. Work in a separate `katas/` module.*

### ☐ T12. Money value object
- **Do:** implement `Money` (a record with `long` minor units + `Currency`) as in blueprint §5.3.
- **Tests:** rounding (`RoundingMode.UNNECESSARY` must fail on `10.005 PLN`), currency mismatch, overflow (`Math.addExact`), non-ISO currency codes.
- **Done when:** all tests pass and you can explain why `double` breaks money (`0.1 + 0.2`).

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T12"._

### ☐ T13. Modern Java features
- **Do:** model transfer states as a **sealed interface** (`Received`, `FundsHeld`, `Submitted`, `Completed`, `Rejected`) and handle them with a `switch` using pattern matching.
- **Done when:** the compiler forces you to handle every state, which you can prove by adding a new state and watching compilation fail.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T13"._

### ☐ T14. Postgres with Testcontainers
- **Do:** set up JUnit 5 + Testcontainers (Postgres 17) + Flyway in `katas/`.
- **Done when:** one integration test creates a table through a migration, inserts a row and reads it back.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T14"._

### ☐ T15. ⭐ The 100-thread transfer test (the most important task)
- **Setup:** 10 accounts with 1,000.00 PLN each. 100 threads each perform 100 random transfers between random accounts.
- **Step 1:** write a naive version (read balance → check → update). **Make the test fail**: the total should change or a balance go negative.
- **Step 2:** fix it with pessimistic locking (`SELECT ... FOR UPDATE`, **locking in sorted id order** to avoid deadlocks).
- **Step 3:** fix it again with optimistic locking (`@Version` + retry), and compare.
- **Invariants to assert:** the total is always 10,000.00 PLN; no balance is ever negative; no deadlock exceptions leak out.
- **Done when:** both fixes pass 10 runs in a row.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T15"._

### ☐ T16. 🔍 Review — Concurrency write-up
- **Deliverable:** `docs/concurrency-notes.md` explaining why the naive version failed, how each fix works, which one you'd choose for a ledger and why.
- **Done when:** I've reviewed it.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T16"._

### ☐ T17. JPA vs jOOQ
- **Do:** implement the T15 transfer once with Spring Data JPA and once with jOOQ.
- **Done when:** you can say which you'd use for the ledger and why, and you've spotted at least one N+1 or dirty-checking surprise in the JPA version.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T17"._

### ☐ T18. Idempotent endpoint
- **Do:** a small Spring Boot app with `POST /transfers` that requires an `Idempotency-Key` header (blueprint §5.3).
- **Tests:** the same key and same body returns the same response **without paying twice**; the same key with a different body → `422`; a missing key → `400 MISSING_IDEMPOTENCY_KEY`; two concurrent requests with the same key → one succeeds, one gets `409`.
- **Done when:** all 4 tests pass.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T18"._

### ☐ T19. Property-based testing
- **Do:** with **jqwik**, generate random sequences of valid double-entry postings.
- **Property:** debits always equal credits, and the sum of all balances is always 0.
- **Done when:** the property holds for 1,000 generated cases, and you've deliberately broken the code once to watch jqwik find a shrunk counterexample.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T19"._

---

## Stage 3 — First vertical slice (weeks 5–8)

*Goal: one complete path through the system: register → open account → deposit → internal transfer → history. Run everything locally in Docker.*

### ☐ T20. Local environment
- **Do:** `docker-compose.yml` with Postgres 17, Keycloak and Mailpit, plus a `Makefile` (`make up`, `make down`, `make reset`).
- **Done when:** `make up` starts everything from a clean machine in under 2 minutes.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T20"._

### ☐ T21. Project skeleton with Spring Modulith
- **Do:** Spring Boot project with the modules `customer`, `accounts`, `ledger`, `payments`, `history` and `shared` (blueprint §5.2). Add a `ModularityTests` class calling `ApplicationModules.of(...).verify()`.
- **Done when:** the verification test passes, and fails when you deliberately import another module's `internal` package.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T21"._

### ☐ T22. 🔍 Review — Story analysis: EPIC-1 Registration/authorization
- **Do:** read EPIC-1 in the PDF. For each story, answer the 7 questions: **invariants, states, failure modes, money impact, security/SCA, events, acceptance-test names**.
- **Deliverable:** `docs/stories/EPIC-1-analysis.md`.
- **Done when:** I've reviewed it.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T22"._

### ☐ T23. Registration and login with Keycloak
- **Do:** Keycloak realm (exported to JSON so it's versioned), user registration, login via OIDC, and the backend as an OAuth2 resource server. The `customer` module creates a customer profile on first login.
- **Done when:** an integration test (Testcontainers Keycloak) gets a token and calls a protected endpoint; an unauthenticated call gets `401`.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T23"._

### ☐ T24. 🔍 Review — ADR-002: Ledger design
- **Deliverable:** `docs/adr/ADR-002-ledger.md`: the chart of accounts, the schema, how holds work, and why entries are immutable. Base it on blueprint §6 and T15/T19.
- **Done when:** I've reviewed it.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T24"._

### ☐ T25. Ledger module
- **Do:** implement blueprint §6.2–6.3 (tables, deferred balance trigger, `REVOKE UPDATE, DELETE`, posting service with sorted locking and an idempotency key). Reuse your jqwik properties from T19.
- **Done when:** property tests pass and an attempt to `UPDATE` a posting as the app role fails.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T25"._

### ☐ T26. 🔍 Review — Story analysis: EPIC-3 Accounts
- **Deliverable:** `docs/stories/EPIC-3-analysis.md` (same 7 questions).

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T26"._

### ☐ T27. Accounts module
- **Do:** open an account (generate a valid Polish IBAN with iban4j), list accounts, show the balance **from the ledger**, plus a test-only "deposit" endpoint that posts `BANK:SETTLEMENT → CUST:AVAILABLE`.
- **Rule:** a customer can only see their own accounts. Write a test proving another user gets `404`, not the data.
- **Done when:** the ownership test passes.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T27"._

### ☐ T28. 🔍 Review — Story analysis: EPIC-5 Bank Transfers (internal only)
- **Deliverable:** `docs/stories/EPIC-5-internal-analysis.md`. Cover `INTERNAL_OWN` and `INTERNAL_BANK` only.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T28"._

### ☐ T29. Internal transfers
- **Do:** `POST /api/v1/transfers` with an `Idempotency-Key` (reuse T18), validation, limits, and ledger postings. Errors use RFC 9457 Problem Details (`INSUFFICIENT_FUNDS`, `LIMIT_EXCEEDED`).
- **Done when:** tests cover success, insufficient funds, a duplicate request, a transfer to an account that isn't yours (for `INTERNAL_OWN`), and the concurrency scenario from T15.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T29"._

### ☐ T30. Transaction history
- **Do:** `GET /api/v1/accounts/{id}/history` with **cursor pagination**, in the response shape from the PDF (p.810). Publish a `TransferCompleted` event with Spring Modulith and build the history from it.
- **Done when:** history appears after a transfer, and pagination stays stable while new transfers arrive.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T30"._

### ☐ T31. API collection and demo
- **Do:** a Bruno or Postman collection that runs the whole slice: register → login → open 2 accounts → deposit → transfer → history.
- **Done when:** someone else can clone the repo, run `make up` and the collection, and see it work.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T31"._

### ☐ T32. 🔍 Review — Slice retrospective
- **Deliverable:** a `LEARNINGS.md` entry plus a short code-review request: the repo link and the 3 parts of the code you're least sure about.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review T32"._

---

## Stage 4 — Events and external payments (weeks 9–14)

*Goal: add Kafka and Temporal because the stories now need them.*

- ☐ **T33.** Run Redpanda locally; externalize Modulith events to Kafka (blueprint §5.3 outbox). Move `history` and a new `notifications` consumer to Kafka, with an idempotent `inbox` table.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T33"_
- ☐ **T34.** 🔍 Design the **`rail-simulator`** (a fake sponsor bank): its API, the ISO 20022 messages it accepts and returns, configurable delay and failure rate.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T34"_
- ☐ **T35.** Build the `rail-simulator` using Prowide ISO 20022: `pacs.008` in → `pacs.002` ACSC/RJCT out, `pacs.004` returns, a daily `camt.053`.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T35"_
- ☐ **T36.** Learn Temporal: complete the official Java tutorial, then write the transfer workflow from blueprint §7.3 with `TestWorkflowEnvironment` tests (timeouts, compensation).
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T36"_
- ☐ **T37.** External transfers end to end: hold → screen (stub) → submit to the simulator → settle or release. Test the rejection and return paths.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T37"_
- ☐ **T38.** Incoming payments: `POST /transfers/inbound` with `pacs.008` XML, deduplication, crediting the account (blueprint §7.5).
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T38"_
- ☐ **T39.** Daily reconciliation job: match `camt.053` against the ledger, send unmatched items to `SUSPENSE` (blueprint §6.5).
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T39"_
- ☐ **T40.** 🔍 Review: ADR-003 (Temporal) and ADR-004 (outbox + Kafka), plus the retrospective.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T40"_

---

## Stage 5 — Deploy on free infrastructure and harden (weeks 15+)

- ☐ **T41.** Create the Oracle Cloud account (**Frankfurt** home region; upgrade to pay-as-you-go; €1 budget alert). Buy a domain through Cloudflare (~$10/year).
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T41"_
- ☐ **T42.** OpenTofu: 2 Ampere VMs + Cloudflare DNS and Tunnel. State in GitLab.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T42"_
- ☐ **T43.** k3s + Flux; CloudNativePG with WAL backups to R2; Redpanda, Keycloak, Temporal and OpenBao via Helm (blueprint §10A).
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T43"_
- ☐ **T44.** CI pipeline: tests → Semgrep → gitleaks → Jib multi-arch image → Trivy → push → Flux deploys.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T44"_
- ☐ **T45.** OpenTelemetry → Grafana Cloud free; a dashboard for transfers by state; one SLO alert.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T45"_
- ☐ **T46.** 🔍 **Restore drill:** restore Postgres from R2 into a scratch namespace, run the ledger invariant checks, record the recovery time.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T46"_
- ☐ **T47.** Security pass: Cloudflare Access on admin UIs, personal DB roles, WAF rate-limit rule, OWASP ZAP baseline scan.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T47"_
- ☐ **T48.** 🔍 Review: final architecture retrospective. Compare what you built with the blueprint, and decide what's next (cards, AI features, a React frontend).
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T48"_

---

## Stage 6 — Optional extensions (after T48)

*Goal: add back-office search the way the blueprint describes it (§9.4): PostgreSQL first, a search engine only where it earns its place.*

- ☐ **T49.** 🔍 Write **ADR-013 (search)**. List every search need in Nostro and choose an engine for each. Answer in your own words: why is PostgreSQL enough for a customer's own transactions, and why isn't it enough for an analyst searching the whole bank?
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T49"_
- ☐ **T50.** Back-office search v1 on PostgreSQL: a `search` module with a `SearchApi` port, implemented with full-text search and `pg_trgm`. One endpoint, back-office role only, every query written to the audit log. Measure it with `EXPLAIN ANALYZE` on at least 1 million generated rows and record where it gets slow.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T50"_
- ☐ **T51.** OpenSearch as a second `SearchApi` implementation: an idempotent Kafka indexer (needs T33), an index mapping you can explain field by field, and a Testcontainers test that deletes the index and rebuilds it by replaying events. Prove that a customer-erasure event removes that customer's documents.
  - 📝 **My understanding:** _write here_
  - 🧑‍🏫 **Mentor review:** _pending — ping me with "review T51"_

---

## Track D — Developer craft (runs alongside Stages 0–4)

*Goal: get back to, and beyond, where you were before your break. Every task answers three questions: **why Nostro needs it**, **how it works inside**, and **how you'll use it** in a real user story. Work in a `playground/` module (or the `katas/` one) unless the task says otherwise.*

| Task | Topic | Do before |
|---|---|---|
| D01 | Toolchain and modern Java | T12 |
| D02 | Build tool: Gradle or Maven, for real | T14 |
| D03 | Spring Boot internals: auto-configuration | T18 |
| D04 | Configuration, profiles and secrets | T18 |
| D05 | REST API craft | T18 |
| D06 | Testing pyramid in Spring | T18 |
| D07 | Logging, correlation IDs and Actuator | T21 |
| D08 | Debugging: debugger, thread dumps, JFR | T15 (do together) |
| D09 | Docker for developers | T20 |
| D10 | Database craft: Flyway, indexes, connection pool | T25 |
| D11 | Git workflow and your first GitLab CI pipeline | T21 |
| D12 | Security: OAuth2, OIDC, JWT | T23 |
| D13 | Resilience: HTTP clients, timeouts, retries, circuit breakers | T37 |

### ☐ D01. Toolchain and modern Java
- **Why:** Nostro targets **Java 25 LTS**. Since your break, the language has gained features the blueprint relies on: records, sealed types, pattern matching for `switch`, virtual threads, sequenced collections.
- **Versions:** see `Nostro-Tech-Stack.md`.
- **Investigate:** SDKMAN (managing several JDKs); the JEP list from Java 17 to 25. Pick the 8 JEPs that matter most to a backend developer.
- **Links:**
  - What each release delivered (read the titles, then pick): [JDK 21](https://openjdk.org/projects/jdk/21/) · [JDK 22](https://openjdk.org/projects/jdk/22/) · [JDK 23](https://openjdk.org/projects/jdk/23/) · [JDK 24](https://openjdk.org/projects/jdk/24/) · [JDK 25](https://openjdk.org/projects/jdk/25/). Every JEP by number: [JEP index](https://openjdk.org/jeps/0).
  - The five areas named above (in each, read "Summary" and "Motivation"): [Records, JEP 395](https://openjdk.org/jeps/395) · [Sealed classes, JEP 409](https://openjdk.org/jeps/409) · [Pattern matching for `switch`, JEP 441](https://openjdk.org/jeps/441) · [Virtual threads, JEP 444](https://openjdk.org/jeps/444) · [Sequenced collections, JEP 431](https://openjdk.org/jeps/431). The other three are your choice.
  - For self-check 2: [Oracle's virtual threads guide for Java 25](https://docs.oracle.com/en/java/javase/25/core/virtual-threads.html) and [JEP 491](https://openjdk.org/jeps/491), which changed the pinning answer in Java 24.
  - Tutorials when a JEP is too dry: [dev.java/learn](https://dev.java/learn/).
- **Do:** install JDK 25 with SDKMAN and set up IntelliJ with it. For each of your 8 JEPs, write a tiny throwaway example **by hand** in `playground/`.
- **Self-check:**
  1. Why is a `record` a good fit for `Money` but a bad fit for a JPA entity?
  2. What problem do virtual threads solve, and what's the one thing that can still pin them to a carrier thread?
  3. What does `sealed` give you that an `enum` doesn't?
- **Done when:** the examples compile and run, and you can say for each JEP where in Nostro you'd use it.
- **Study guide:** see 📖 below: the five given JEPs in plain words, a shortlist for your other three, how to set up `playground/`, and 5 extra self-check questions. No code on purpose.

#### 📖 Study guide: modern Java (17 → 25) in plain words

> Read it once (about 30 minutes), then open the JEPs it points to.
> **What is NOT here on purpose:** Java code. Writing the `playground/` examples by hand is the point of D01, so each feature below says *what your example should show*, not how to write it. Stuck? Use the hint ladder (`hint 1 D01` …).
> Also not here: the answers to the three self-check questions. The guide gives you the facts; you connect them.
> Written 2026-10-14. JEP numbers and statuses were checked on openjdk.org.

##### 0. Where you are in D01

| Part | Status |
|---|---|
| SDKMAN, JDK 25.0.4 Temurin, IntelliJ SDK | ✅ done 2026-10-10 |
| Pick 8 JEPs (5 are given, you pick 3) | ☐ |
| One hand-written example per JEP in `playground/` | ☐ |
| Self-check answers + "where in Nostro" for each JEP | ☐ |

##### 1. How to read a JEP in five minutes

A **JEP** (JDK Enhancement Proposal) is the design document behind a Java feature. They look long, but you only need four parts:

| Part                  | What you get from it                                                                                          |
| --------------------- | ------------------------------------------------------------------------------------------------------------- |
| **Summary**           | One paragraph: what it is                                                                                     |
| **Motivation**        | *Why* it exists: the pain before it. **Read this one most carefully**; it's what you'll explain in interviews |
| **Goals / Non-Goals** | What it deliberately does **not** try to do (often the most surprising part)                                  |
| **Description**       | The details. Skim it; come back when you write your example                                                   |

###### The status words matter

Look at the title of a JEP before you fall in love with it:

| Word in the title | Meaning | Use in Nostro? |
|---|---|---|
| *(nothing)* | **Final.** Part of the language, stable | ✅ yes |
| **Preview** | Finished design, but may still change or be dropped; needs `--enable-preview` to compile **and** run | ❌ no |
| **Incubator** | An API still being shaped, in a separate `jdk.incubator` module | ❌ no |
| **Experimental** | A JVM feature you switch on with flags, not ready for production | ❌ no |

**Real sample of why this matters:** *String Templates* was a preview in Java 21 and 22, and then **removed** in Java 23. Code written with it simply stopped compiling. A bank's codebase can't afford that, so **Nostro uses final features only**.

###### The releases you are catching up on

Java releases every six months; every two years one is **LTS** (long-term support; companies stay on these). You left around 17 and are now on 25:

```
17 (LTS) ─ 18 ─ 19 ─ 20 ─ 21 (LTS) ─ 22 ─ 23 ─ 24 ─ 25 (LTS, Sep 2025)
```

Most of what changed how people *write* Java landed in **21**. Releases 22–25 mostly finished things that were previews in 21, plus JVM speed-ups.

##### 2. The five given JEPs, explained

For each: the pain before it, the idea, an everyday picture, where Nostro uses it, and what your playground example should prove.

###### 2.1 Records: [JEP 395](https://openjdk.org/jeps/395) (final in Java 16)

- **Pain before:** a class that only carries data (say, an amount and a currency) needed fields, a constructor, getters, `equals`, `hashCode` and `toString`: 50 lines of noise, and one forgotten field in `equals` was a real bug.
- **Idea:** you declare *only the components*; Java generates the rest. A record **is its data**: two records with the same values are equal.
- **Facts to keep in mind** (you'll need them for self-check 1):
  - all fields are **final**, so a record can't change after it's built;
  - the class itself is **final**, so you can't extend it;
  - it has **one canonical constructor** (all components); there's no no-argument constructor unless you write one that calls the canonical one;
  - `equals`/`hashCode` use **all** components;
  - you can add validation in a **compact constructor**.
- **Everyday picture:** a banknote. Two €50 notes are worth the same; nobody "updates" a banknote.
- **Nostro:** `Money` (T12), API request/response bodies (DTOs), events like "transfer completed".
- **Your example should show:** two equal records being `equals`, a compact constructor rejecting bad input (e.g. a negative amount or missing currency), and that you can't change a field after creation.

###### 2.2 Sealed classes: [JEP 409](https://openjdk.org/jeps/409) (final in Java 17)

- **Pain before:** an interface like `PaymentResult` could be implemented by *anyone*, anywhere. The compiler couldn't know all the possible results, so every `switch`/`if` chain needed an "else, should never happen" branch.
- **Idea:** the type **lists its allowed subtypes** (`permits`). Nobody else can join. Now the compiler knows the complete list.
- **Everyday picture:** a form with exactly three tick boxes. Not a free-text field.
- **Facts to keep in mind** (for self-check 3): each permitted subtype is its **own class or record**, so it can have **its own fields** and its own number of instances. Compare that with what an `enum` constant can be.
- **Nostro:** the outcome of a payment, e.g. *Settled*, *Rejected (with a reason code)*, *Returned (with the return id)*. Remember T02: `ACSC`, `RJCT` + `AC04`, `pacs.004`. Each outcome carries **different** data.
- **Your example should show:** a sealed type with three record subtypes holding different data, and what the compiler says when a fourth class tries to implement it.

###### 2.3 Pattern matching for `switch`: [JEP 441](https://openjdk.org/jeps/441) (final in Java 21), with record patterns: [JEP 440](https://openjdk.org/jeps/440)

- **Pain before:** `if (x instanceof A) { A a = (A) x; … } else if (x instanceof B) …`: casts everywhere, easy to miss a case.
- **Idea:** a `switch` can branch on the **type** of a value, and with record patterns it can **unpack** the record's components in the same step. Combined with a sealed type, the compiler checks that **every case is covered** (exhaustiveness), so no `default` is needed.
- **Everyday picture:** a post-office sorting machine: each kind of parcel goes down its own chute, and the machine refuses to start if a parcel kind has no chute.
- **Nostro:** turning a payment outcome (2.2) into a ledger action or an API response.
- **Your example should show:** a `switch` over your sealed type from 2.2 *without* `default`; then add a fourth permitted subtype and read the compile error. That error is the whole point of the feature.

###### 2.4 Virtual threads: [JEP 444](https://openjdk.org/jeps/444) (final in Java 21), updated by [JEP 491](https://openjdk.org/jeps/491) (Java 24)

- **Pain before:** one request = one **platform thread** = one operating-system thread, about 1 MB of stack and expensive to create. A web server had maybe 200 of them. If each request waits 300 ms for the database, those 200 threads are mostly **waiting**, and request 201 queues up. The workaround was reactive programming (`Mono`, `Flux`), which is hard to read and debug.
- **Idea:** a **virtual thread** is a cheap thread managed by the JVM. When it blocks (waits for the database, an HTTP call…), the JVM **unmounts** it and the real OS thread underneath (the **carrier**) runs another virtual thread. You can have millions of them, and you keep writing simple blocking code.
- **Everyday picture:** a restaurant. Old model: one waiter per table, standing still while the kitchen cooks. Virtual threads: a few waiters; while one table's food cooks, the waiter serves other tables.
- **What it does *not* do:** make CPU-heavy work faster. It helps when threads **wait** (I/O), not when they **compute**.
- **Pinning (self-check 2):** sometimes a virtual thread can't unmount and holds its carrier while it waits. That's called **pinning**. The answer to "what pins?" **changed in Java 24** with JEP 491, so old blog posts give an outdated answer. Read JEP 491's section on what *still* pins after it, and the Oracle guide linked in D01.
- **Nostro:** this is why the blueprint says "no reactive in the core": virtual threads cover the scalability (decision of 2026-10-10). Spring Boot turns them on with one property; you'll find it yourself in D03/D04.
- **Your example should show:** start 10,000 tasks that each sleep for one second, first with a fixed pool of platform threads and then with virtual threads. Time both. The difference is the lesson.

###### 2.5 Sequenced collections: [JEP 431](https://openjdk.org/jeps/431) (final in Java 21)

- **Pain before:** "give me the last element" was `list.get(list.size() - 1)` for a `List`, something else for a `Deque`, and an awkward iteration for a `LinkedHashSet`. No common type for "a collection that has an order".
- **Idea:** new interfaces (`SequencedCollection`, `SequencedSet`, `SequencedMap`) with the same methods for first, last and a reversed view, on every ordered collection.
- **Everyday picture:** every queue now has a clear "front" and "back" label, whatever kind of queue it is.
- **Nostro:** transaction history: the latest booking, or the list shown newest first (T30).
- **Your example should show:** the first/last/reversed methods on a `List`, a `LinkedHashSet` and a `LinkedHashMap`, and one surprise: try them on an immutable list and see what happens for the methods that *add* elements.

##### 3. Choosing your other three

Pick three that you can **connect to a Nostro task**; that's the "Done when". All below are **final** in Java 25 unless marked.

| JEP | Final in | In plain words | Where Nostro might use it |
|---|---|---|---|
| [394](https://openjdk.org/jeps/394) Pattern matching for `instanceof` | 16 | Test the type and get a typed variable in one step, no cast | Everywhere you used to cast |
| [378](https://openjdk.org/jeps/378) Text blocks | 15 | Multi-line strings without `\n` and `+` | SQL in jOOQ/JDBC (T17), JSON in tests |
| [456](https://openjdk.org/jeps/456) Unnamed variables & patterns | 22 | Write `_` for a value you must declare but don't use | Pattern matches where you need only one component |
| [485](https://openjdk.org/jeps/485) Stream gatherers | 24 | Your own intermediate stream steps, e.g. "group into windows of 3" | Batching payments, running balances in history |
| [506](https://openjdk.org/jeps/506) Scoped values | 25 | Pass data down a call chain without method parameters; a safer, cheaper `ThreadLocal` that fits virtual threads | The current user or correlation id per request (D07) |
| [513](https://openjdk.org/jeps/513) Flexible constructor bodies | 25 | Run checks *before* calling `super(...)` / `this(...)` | Validating input before building a parent class |
| [512](https://openjdk.org/jeps/512) Compact source files & instance `main` | 25 | A runnable Java file without the class/`static` ceremony | Your `playground/` itself! Run single files with `java File.java` |
| [439](https://openjdk.org/jeps/439) Generational ZGC (+ [474](https://openjdk.org/jeps/474)) | 21 | A garbage collector with very short pauses, now split into young/old generations | Latency of the payment API under load (later tasks) |
| [467](https://openjdk.org/jeps/467) Markdown documentation comments | 23 | Write Javadoc in Markdown instead of HTML | Documenting the `Money` API |
| [491](https://openjdk.org/jeps/491) Synchronize virtual threads without pinning | 24 | `synchronized` no longer pins virtual threads | Already part of 2.4; counts only if your example shows it |
| [505](https://openjdk.org/jeps/505) Structured concurrency | **Preview** | Treat several parallel subtasks as one unit: if one fails, cancel the others | ❌ Not for Nostro yet; know that it exists |

**Advice:** a good set has at least one **language** feature, one **API** feature and one **JVM/runtime** feature, because interviewers ask about all three kinds. Write *why* you chose each in your 📝 section; the reasoning counts as much as the choice.

##### 4. Setting up `playground/`

- `playground/` is a throwaway folder. Put it **next to** the future Nostro code, not inside it, and decide yourself whether it goes into Git (tell me why in your notes).
- One file per JEP, named so the number is visible.
- Thanks to JEP 512 (and [458](https://openjdk.org/jeps/458), multi-file source launch) you can run a single file with `java` directly, with no Maven project. Try it: it's the fastest feedback loop you'll get.
- At the top of each file, write a comment with three lines: **JEP number and title**, **the pain it removes** (one sentence, your words), **where Nostro uses it**.
- Each example must **prove something**: print a result you can check, or deliberately produce the compile error the feature exists to give you (sections 2.2 and 2.3).

##### 5. Self-check questions

Answer these in **D01 → 📝 My understanding**, short and in your own words, then ping me with `review D01`.

**From the task (required):**

1. Why is a `record` a good fit for `Money` but a bad fit for a JPA entity? *(Put the record facts from 2.1 next to what Hibernate needs from an entity: look up the JPA rules for entity classes.)*
2. What problem do virtual threads solve, and what's the one thing that can still pin them to a carrier thread? *(Be careful: the answer depends on the Java version. Say which version your answer is for.)*
3. What does `sealed` give you that an `enum` doesn't?

**Extra, to check your understanding of this guide:**

4. A colleague wants to use structured concurrency in the payment service because "it's in Java 25". What do you answer?
5. Nostro's ledger code does heavy calculations for interest on 1 million accounts. Will switching to virtual threads make that job faster? Why or why not?
6. You have a sealed `PaymentOutcome` with three subtypes and a `switch` over it with no `default`. Someone adds a fourth subtype. When do you find out: at compile time, at test time, or in production? Which two features together give you that?
7. Why is it a problem to keep the current user in a `ThreadLocal` when you run a million virtual threads? Which JEP from section 3 is the answer?
8. Name the three JEPs you picked, one sentence each on *why*.

##### Sources

- OpenJDK release pages: [JDK 21](https://openjdk.org/projects/jdk/21/) · [JDK 22](https://openjdk.org/projects/jdk/22/) · [JDK 23](https://openjdk.org/projects/jdk/23/) · [JDK 24](https://openjdk.org/projects/jdk/24/) · [JDK 25](https://openjdk.org/projects/jdk/25/) (statuses in this guide come from these pages)
- [JEP index](https://openjdk.org/jeps/0) and the individual JEPs linked above
- Oracle, [Virtual threads guide for Java 25](https://docs.oracle.com/en/java/javase/25/core/virtual-threads.html)
- [dev.java/learn](https://dev.java/learn/) for tutorials when a JEP is too dry

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D01"._

### ☐ D02. Build tool: Gradle or Maven, for real
- **Why:** Nostro is multi-module (Modulith modules, `rail-simulator`, `katas`). When a build breaks because of a dependency conflict, you need to know how resolution works, not just paste a `<dependency>`.
- **Investigate:** the build lifecycle (Gradle tasks or Maven phases); the wrapper (`gradlew`/`mvnw`); BOMs and platform dependencies (`spring-boot-dependencies`); dependency scopes or configurations; how version conflicts are resolved; unit tests vs integration tests (Surefire/Failsafe, or separate Gradle source sets).
- **Do:**
  1. Pick **Gradle (Kotlin DSL)** or **Maven** and write 3 sentences in your notes justifying the choice.
  2. Build a 2-module project by hand (`money` library + `app` that depends on it), with the wrapper committed.
  3. Deliberately add two libraries that pull different versions of the same transitive dependency. Find the conflict with the dependency tree command and fix it the right way.
- **Self-check:**
  1. Why must the wrapper be committed to Git?
  2. What's the difference between declaring a version in a BOM and declaring it on the dependency itself?
  3. Why are integration tests kept out of the fast test task?
- **Done when:** `./gradlew build` (or `./mvnw verify`) passes on a clean clone and you can explain every line of your build file.

#### 📝 My understanding

**Step 1: Maven or Gradle (2026-10-15)**

The reason why we should choose Maven over Gradle is that; if you know once project structure you can apply it for other projects same , there is no custom logic hidden in buld file so broken is easier to debug , every maven project has the same folder src/main/java. In big project it creates bottleneck since it does less cache on the other hand gradle much faster than Maven , it reuse results from earlier build, however It is hard to learn you need to understand tasks, configurations and kotlin dsl, every gradle project can look different you have to learn each one again

Why the slower speed doesn't hurt us: it is because Nostro is not that much big project first of all and engineer factors as well

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D02"._

### ☐ D03. Spring Boot internals: auto-configuration
- **Why:** Spring Boot creates dozens of beans you never wrote (`DataSource`, `ObjectMapper`, the security filter chain). When one of them does the wrong thing in production, "magic" isn't an answer.
- **Investigate:** `@SpringBootApplication` broken into its 3 annotations; the `AutoConfiguration.imports` file; `@Conditional...` annotations; the bean lifecycle; what Spring Boot 4 changed compared with 3.x (Spring Framework 7).
- **Do:**
  1. Start an app with `--debug` and read the **condition evaluation report**. Find out why `DataSourceAutoConfiguration` did or didn't match.
  2. Write your own tiny auto-configuration: a `ClockProvider` bean that is only created when `nostro.clock.fixed=true`, and that steps aside if the application defines its own bean.
- **Self-check:**
  1. Where does the `DataSource` bean come from when you only added a starter and a URL?
  2. What does `@ConditionalOnMissingBean` protect you from?
  3. Why does a banking app want an injectable `Clock` instead of `Instant.now()`?
- **Done when:** a test proves your bean appears with the property, disappears without it, and backs off when the application defines its own.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D03"._

### ☐ D04. Configuration, profiles and secrets
- **Why:** Nostro runs in at least 3 places (your laptop, Testcontainers, k3s). The same jar must behave differently in each **without being rebuilt**, and secrets must never reach Git.
- **Investigate:** `application.yaml` vs `application-local.yaml`; how profiles are activated; the **property source precedence order** (command line, environment variables, profile files, defaults); relaxed binding (`SPRING_DATASOURCE_URL` → `spring.datasource.url`); `@ConfigurationProperties` with records + validation vs `@Value`; `spring.config.import`; the 12-factor app, "Config" section.
- **Do:**
  1. Create an `nostro.transfers` config group: `daily-limit` (a `Money` or amount + currency), `max-per-transfer`, `enabled-types` (a list).
  2. Bind it to a validated `@ConfigurationProperties` record. The app must **refuse to start** if a limit is negative or missing.
  3. Override `daily-limit` in 4 different ways (default file, `local` profile file, environment variable, command-line argument), and record in your notes which one wins and why.
  4. Put a fake DB password in a place that's git-ignored and prove it never shows up in `git status`.
- **Self-check:**
  1. Why is `@ConfigurationProperties` better than `@Value` for anything larger than one value?
  2. In k3s, where will the real DB password come from? (Look at blueprint §10A: OpenBao + External Secrets.)
  3. What goes in `application.yaml` and what must never go there?
- **Done when:** the invalid-config startup failure has a clear error message, and your precedence experiment is written up in your notes.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D04"._

### ☐ D05. REST API craft
- **Why:** every Nostro user story ends in an endpoint. The mobile app and the auditors both depend on it being predictable: correct status codes, validation, consistent errors, a contract.
- **Investigate:** HTTP semantics (safe, idempotent, `201` + `Location`, `409` vs `422`); DTOs vs domain objects; Bean Validation (Jakarta Validation 3.1); **RFC 9457 Problem Details** and Spring's `ProblemDetail`; `@RestControllerAdvice`; springdoc-openapi; API-first vs code-first (blueprint §5).
- **Do:** build `POST /api/v1/beneficiaries` and `GET /api/v1/beneficiaries/{id}` (in memory, no DB). Validate IBAN format, name length and currency. Every error comes back as `application/problem+json` with your own `code` field (`VALIDATION_FAILED`, `BENEFICIARY_NOT_FOUND`). The OpenAPI UI must document both endpoints and their errors.
- **Self-check:**
  1. Why should you never return a JPA entity from a controller?
  2. When is `404` the right answer for a resource that exists (think T27)?
  3. What's the argument for API-first in a team with a mobile app?
- **Done when:** a wrong request never produces a stack trace or a Spring default error page.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D05"._

### ☐ D06. Testing pyramid in Spring
- **Why:** in banking, tests are your proof, not a formality. But a suite that takes 15 minutes won't get run. You need to know which kind of test catches which bug, and what it costs.
- **Investigate:** JUnit 5 (lifecycle, `@ParameterizedTest`, `@Nested`); AssertJ; Mockito and **when not to mock**; slice tests (`@WebMvcTest`, `@DataJpaTest`/`@JdbcTest`); `@SpringBootTest`; Testcontainers with `@ServiceConnection`; context caching.
- **Do:** test the D05 feature at 3 levels: a pure unit test of the validation logic, a `@WebMvcTest` for the controller and error format, and one `@SpringBootTest` end to end. Time each level and write the numbers in your notes.
- **Self-check:**
  1. What bug would the `@WebMvcTest` catch that the unit test can't?
  2. Why does mocking the repository in a ledger test give you false confidence? (Remember T15.)
  3. What breaks Spring's test context cache and makes the suite slow?
- **Done when:** you can say which level you'd use for each of these: an IBAN validator, a transfer limit rule, a DB constraint, a JSON error format.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D06"._

### ☐ D07. Logging, correlation IDs and Actuator
- **Why:** when a customer says "my transfer disappeared", logs are how you find out what happened. They must be searchable, linked by request, and must **not** leak an IBAN or a name (GDPR, blueprint §8.4 Data protection).
- **Investigate:** SLF4J vs Logback; log levels and when to use each; Spring Boot's built-in **structured logging** (JSON, ECS or Logstash format); MDC; Actuator endpoints (`health`, `info`, `metrics`, `loggers`) and how to expose them safely.
- **Do:**
  1. Switch to JSON structured logs in every profile except `local`.
  2. Add a filter that reads the W3C `traceparent` or generates a trace ID, puts it in the MDC as `traceId` and returns it in `X-Trace-Id` (NST-7).
  3. Mask IBANs in logs (`PL61****1287`), at the logger level, not by remembering at every call site.
  4. Change a package's log level at runtime through `/actuator/loggers`.
- **Self-check:**
  1. Why does the MDC break with async code or virtual threads, and how do you carry it over?
  2. Which Actuator endpoints must never be public, and why?
  3. What's wrong with `log.info("Transfer: " + transfer)`?
- **Done when:** one request produces log lines that all carry the same correlation ID and contain no full IBAN.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D07"._

### ☐ D08. Debugging: debugger, thread dumps, JFR
- **Why:** T15 will deadlock and lose money on purpose. You need to see *why* with tools, not by guessing.
- **Investigate:** IntelliJ conditional breakpoints, "Evaluate expression", and thread-level suspend; `jcmd <pid> Thread.print` / `jstack`; reading a thread dump (states, "waiting to lock", "locked"); Java Flight Recorder and JDK Mission Control; Postgres `pg_locks` and `pg_stat_activity`.
- **Do (alongside T15):**
  1. Make two threads deadlock on two Java locks, take a thread dump, and point to the exact lines.
  2. Make two transactions deadlock in Postgres (lock A→B vs B→A), and catch it both in the Postgres log and in `pg_locks`.
  3. Record 60 seconds of JFR during the 100-thread test and find the hottest method.
- **Self-check:**
  1. Why does sorted lock order prevent the deadlock?
  2. What's the difference between a Java-level deadlock and a database deadlock, and which one does Postgres resolve for you?
- **Done when:** you've written up both deadlocks with evidence (dump excerpt + `pg_locks` query result).

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D08"._

### ☐ D09. Docker for developers
- **Why:** Testcontainers, `docker-compose` (T20), Jib (T44) and k3s (T43) are all built on the same ideas. If you understand images, layers and networks now, Stage 5 will feel familiar.
- **Investigate:** image vs container; layers and caching; volumes; bridge networks and DNS by service name; `docker compose` health checks and `depends_on`; multi-stage Dockerfile vs Jib vs Buildpacks; `arm64` vs `amd64` (blueprint: Oracle Ampere is ARM).
- **Do:**
  1. Write a multi-stage `Dockerfile` for the D05 app by hand. Check the image size.
  2. Build the same app with Jib and compare size, layers and build time.
  3. Run the app and Postgres with Compose. The app connects to the DB **by service name**.
- **Self-check:**
  1. Why does `localhost:5432` fail from inside the app container?
  2. Why does Jib not need a Docker daemon, and why does that matter in CI?
  3. Why should the image not run as root?
- **Done when:** `docker compose up` on a clean machine starts both and the app reports healthy.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D09"._

### ☐ D10. Database craft: Flyway, indexes, connection pool
- **Why:** the ledger will hold millions of postings. A missing index turns a history page into a 5-second query; a bad migration can break a deploy that can't be rolled back.
- **Investigate:** Flyway versioned vs repeatable migrations, checksums, and why applied migrations are never edited; expand/contract migrations (zero-downtime changes); B-tree and composite indexes, index column order; `EXPLAIN (ANALYZE, BUFFERS)`; HikariCP pool sizing, and why bigger isn't better.
- **Do:**
  1. Load 1 million fake postings into a table. Run a "last 20 postings for an account" query and capture `EXPLAIN ANALYZE` before and after adding the right composite index.
  2. Edit an already-applied migration and watch Flyway fail. Write down the correct way to fix a mistake instead.
  3. Rename a column using expand/contract across 3 migrations.
- **Self-check:**
  1. Why does column order matter in `(account_id, created_at)`?
  2. With virtual threads, why can the connection pool become the new bottleneck?
- **Done when:** your notes contain both query plans with timings and a one-line explanation of the difference.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D10"._

### ☐ D11. Git workflow and your first GitLab CI pipeline
- **Why:** working solo is exactly when discipline slips. A pipeline that runs your tests on every push is your only reviewer at 1 a.m. The blueprint uses **GitLab CI** (§10A).
- **Investigate:** trunk-based development with short-lived branches; Conventional Commits; rebase vs merge; `.gitlab-ci.yml` stages, jobs, cache, artifacts; gitleaks as a pre-commit hook.
- **Do:**
  1. Work on a branch per task and merge through a merge request to yourself, even though you're alone.
  2. Write a pipeline with 2 stages: `build` (compile + unit tests) and `integration` (Testcontainers tests). Cache dependencies so the second run is faster.
  3. Add gitleaks as a pre-commit hook and prove it blocks a fake secret.
- **Self-check:**
  1. How do Testcontainers tests get Docker inside GitLab's shared runners?
  2. Why should a red pipeline block the merge?
- **Done when:** a merge request shows a green pipeline, and a commit with a fake AWS-style key is rejected locally.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D11"._

### ☐ D12. Security: OAuth2, OIDC, JWT
- **Why:** T23 wires in Keycloak. Without understanding the flows you'll copy a `SecurityFilterChain` from Stack Overflow and not know what it allows.
- **Investigate:** OAuth2 roles (resource owner, client, authorization server, resource server); the authorization code flow with **PKCE**; OIDC ID token vs access token; JWT structure and signature verification (JWKS); token lifetime and refresh; Spring Security's filter chain; the OWASP API Security Top 10, especially **BOLA** (broken object-level authorization).
- **Do:**
  1. Draw the authorization-code + PKCE flow between the mobile app, Keycloak and the Nostro backend.
  2. Decode a real Keycloak token by hand (base64) and explain every claim.
  3. List every filter in your app's security chain (enable debug logging to see them).
- **Self-check:**
  1. Why does the backend never see the user's password?
  2. Why is checking the JWT not enough to stop user A reading user B's account? (That's T27.)
  3. Where does SCA "dynamic linking" fit into this picture (T03)?
- **Done when:** your diagram and token explanation are in your notes.

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D12"._

### ☐ D13. Resilience: HTTP clients, timeouts, retries, circuit breakers
- **Why:** in Stage 4 Nostro calls a sponsor bank (the `rail-simulator`). External systems are slow, flaky and sometimes down. A retry without idempotency can **pay twice**.
- **Investigate:** Spring `RestClient` and HTTP interface clients; connect vs read timeouts; retries with exponential backoff and jitter; circuit breaker states; bulkheads; Resilience4j with Spring Boot; how retries interact with idempotency keys (T18).
- **Do:** build a tiny "flaky server" (random delays and `503`s) and a client for it. Add, one at a time: timeouts, retry with backoff, then a circuit breaker. For each step, record in your notes what happens when the server is down for 30 seconds.
- **Self-check:**
  1. Which errors are safe to retry and which aren't?
  2. Why does a circuit breaker protect **your** service, not the other one?
  3. If the sponsor bank times out after receiving your `pacs.008`, did the payment happen? What does Nostro do next?
- **Done when:** your notes show the behaviour at each step, and you can answer self-check 3 with reference to Temporal (T36).

#### 📝 My understanding

> _Write your notes, answers, questions and links to your files here._

#### 🧑‍🏫 Mentor review

> _Pending — ping me with "review D13"._

---

## Reading list

| Resource | Used in |
|---|---|
| Modern Treasury — *Accounting for Developers* (parts 1–3) | T01 |
| Square Engineering — *Books: an immutable double-entry accounting database service* | T01 |
| European Payments Council — SEPA SCT / SCT Inst overviews | T02 |
| *Learning Domain-Driven Design* — Vlad Khononov | T07 |
| *Designing Data-Intensive Applications* — Martin Kleppmann, ch. 7 | T08 |
| Spring Modulith reference documentation | T21, T30 |
| Temporal Java SDK tutorials | T36 |
| Prowide ISO 20022 documentation | T35 |
| PostgreSQL documentation: "Full Text Search" and `pg_trgm` | T49, T50 |
| OpenSearch documentation: "Mappings", "Text analysis" and "Query DSL" | T49, T51 |
| CloudNativePG documentation (backup and recovery) | T43, T46 |
| OpenJDK JEP index (Java 17 → 25) | D01 |
| Gradle user manual *or* Maven "Introduction to the Dependency Mechanism" | D02 |
| Spring Boot reference: "Creating Your Own Auto-configuration", "Externalized Configuration", "Logging", "Actuator" | D03, D04, D07 |
| The Twelve-Factor App (12factor.net), sections III and XI | D04, D07 |
| RFC 9457 — Problem Details for HTTP APIs | D05 |
| Testcontainers and Spring Boot testing reference | D06 |
| *Use The Index, Luke!* — Markus Winand (free online) | D10 |
| GitLab CI/CD YAML reference | D11 |
| *OAuth 2.0 Simplified* — Aaron Parecki (free online); OWASP API Security Top 10 | D12 |
| Resilience4j documentation; *Release It!* — Michael Nygard, ch. 5 (Stability Patterns) | D13 |
