# Discussion: what a real neobank needs that Nostro has not planned, and what Node.js owns (2026-12-19)

- **Date:** 2026-12-19
- **Asked by:** Agshin: "Apart from the planned services, find the real needs of our app, the way real fintechs work. Not an invention, not a patch: a service (or services) in Node.js that works with the existing services as one body."
- **Written by:** Claude, as senior product owner and system designer
- **Status:** proposal. Nothing is decided. Nothing is in Jira.
- **Related:** `2026-12-19-nodejs-developer-service.md` (same day). `account-service` is already in our plan (FRD §2.7), so this page looks beyond the plan. `account-service` stays the base: every service below reads from it.
- **FRD:** `docs/frd/VoP-Service-FRD.md` (v0.3, 2026-12-19): one-minute summary, golden rules, VoP from zero (Part A), the architecture in pictures (Part B), requirements, API and phases.
- **Diagrams:** https://claude.ai/artifact/Pp5C2zmEeRiwgd9w6wLEY3 (private until shared): the whole cell with 14 numbered lines and a step picker (V1–V5), the inside of `vop-service`, the three routes, "we ask" and "they ask" step by step, and how the directory copy stays correct.

## The answer in short

1. **One rule for every future service:** *Java moves money. Node.js checks, shows and talks for the bank.* A service that moves or decides money (ledger, payments, cards, fees) is Java. A service that only checks, shows or communicates can be Node.js.
2. **The first Node.js service: `vop-service`** (Verification of Payee). Before a customer pays, it checks that the IBAN belongs to the name they typed. It also answers other banks that ask the same about Nostro's customers. EU law requires it, with fixed dates.
3. **The next two**, when their inputs exist: `document-service` (statements, the yearly fee statement, letters) and `open-banking-service` (the PSD2 API for licensed third-party apps).

## How I checked

A need counts as **real** only when the law or real banks prove it. A service **fits Nostro** only when it has one clear job, overlaps with no planned service, and uses our existing patterns.

1. **The industry map of bank jobs.** BIAN (Banking Industry Architecture Network) is a group of banks and vendors. It publishes a map of about 300 "service domains": the standard names for the jobs inside a bank. Banks use it as a checklist. We use it the same way, without copying it.
2. **The law** every EU bank must follow: PSD2, the Instant Payments Regulation (IPR), the new Payment Services Regulation (PSR), GDPR, and the Polish payment services act.
3. **What real banks run:** Monzo (about 3,000 small services), the Dutch IBAN-name check (since 2017), the UK Confirmation of Payee (since 2020), PKO Bank Polski, and neobanks that run Node.js (Neo Financial: TypeScript in all its services; PayPal: Node.js at large scale).
4. **Nostro's own plan:** the FRD, the blueprint, epics E6 (markets) and E7 (cards).

## The map: what a real EU neobank needs, and what Nostro has

**Already in our plan (no gap):** login and SCA (Keycloak), onboarding and KYC (`customer-service`, `kyc-service`), bank accounts (`account-service`), the ledger, payments (`payment-service`), cards (E7), limits and market rules (`compliance-service`), sanctions and AML (vendors through compliance), notifications (T33), history and insights (blueprint §15), regulatory reports (`reporting-service`), the audit trail (FR-13), the back-office console, reference data (rates, holidays).

**Real needs with no owner yet:**

| # | Need | Why it is real (proof) | Nostro today |
|---|---|---|---|
| N1 | **Payee check (Verification of Payee, VoP):** check that the IBAN belongs to the payee's name before the customer confirms a transfer | IPR (EU 2024/886): euro area since 9 Oct 2025, non-euro countries like Poland by 9 Jul 2027. The PSR (agreed Nov 2025) extends it to all credit transfers and makes the bank liable when the check fails and fraud follows. | One paragraph in blueprint §7.4 ("build it in from the start"). No service, no FRD. |
| N2 | **Customer documents:** monthly statements, the yearly fee statement, account confirmation letters, contract changes on a "durable medium" (a file the customer can keep and that cannot change) | PSD2 Art. 57–58 (information on every payment; countries may require it monthly and free). Polish payment services act: a fee statement at least once a year, free, and within 2 weeks after an account is closed (Art. 32b). | Nothing. FR-6 is an API list of postings, not a document. |
| N3 | **Open banking API:** licensed apps read accounts and start payments, with the customer's permission | PSD2 RTS Art. 31–32: every bank with online accounts must offer it, with service levels at least as good as its own app. Poland uses the PolishAPI standard. The PSR adds a "permission dashboard" for the customer. | One line in blueprint §14. No service. |
| N4 | **Complaints and disputes** | PSD2 Art. 101: answer within 15 business days (35 in special cases). Card disputes (chargebacks). | Nothing. Card disputes are "later" in E7. |
| N5 | **Pricing and plans:** who decides a fee, and the monthly plan fee | Every neobank lives on plans and fees (Revolut, N26, Monzo). The yearly fee statement (N2) needs the fee data. | FRD example 2 charges a 1.00 PLN fee, but no service decides that amount. |
| N6 | **Privacy requests:** a customer asks for a copy of their data, or asks to delete it | GDPR Art. 15 and 17, balanced against the 5-year AML retention. | Nothing. |

## The filter: which needs fit Node.js and the whole body

The rule: does the service move or decide money? Then Java. Does it only check, show or talk? Then Node.js.

| Need | Moves or decides money? | Fits Node.js? | Can start | Verdict |
|---|---|---|---|---|
| N1 VoP | No | Yes: a JSON API, an answer within 1 second, text matching | **Now** (rules, API, a simulator); real names after `account-service` | **Node.js, first** |
| N2 Documents | No | Yes: templates, PDF, files | After the statement (NST-19) and `account-service` | **Node.js, second** |
| N3 Open banking | No (payments go through `payment-service`) | Yes: an API with consents and certificates | After Keycloak and `payment-service` | **Node.js, third** |
| N4 Complaints | Starts refunds and reversals | Possible | After payments and cards exist | Later, with the back-office work |
| N5 Pricing | **Yes**: it decides amounts | No | After Phase 1 | **Java** |
| N6 Privacy | No | Possible | When several services hold personal data | Later, platform work |

## Why `vop-service` first

**1. It is law, with dates.**
- Euro area: in force since **9 October 2025**.
- Poland (non-euro): by **9 July 2027** for euro transfers. For złoty transfers, a separate Polish law is being prepared. A ZBP (Polish Bank Association) talk from April 2026 expects it around Q3 2028.
- The PSR (agreed in November 2025, being finalised) extends the check to **all** credit transfers. It makes the bank **liable** when a failed check contributes to fraud.

**2. Real banks do it now.**
- The Netherlands since 2017 (SurePay's IBAN-name check). The UK since 2020 (Confirmation of Payee, more than one million checks a day).
- Euro area, first days after go-live (Worldline's numbers): 61% match, 25% close match, 14% no match. **Two checks out of five are not a clean match.** Matching quality is a real product problem.
- PKO Bank Polski already answers these checks for its own accounts (since September 2026).

**3. It fits the whole body.** It works with `payment-service`, `account-service`, `customer-service`, the audit trail, the market cells and the fraud checks (next section).

**4. It fits Node.js.** It is an API that must answer fast (the scheme allows 5 seconds at most; the target is 1 second or less). It does lots of text work (names, accents, word order) and no money work.

**5. It can start now.** The matching rules, the API and a simulator of other banks need nothing else. Real customer names come later, from `account-service` and `customer-service`.

## What `vop-service` does: two directions

**Direction 1, we ask (Nostro's customer pays):**
1. The customer types "Anna Kowalska" and an IBAN.
2. Before the customer confirms (before SCA), `payment-service` asks `vop-service`.
3. `vop-service` asks Anna's bank through a routing service (the RVM: Routing and Verification Mechanism). It finds the bank's address in the EPC Directory Service.
4. The app shows the answer:
   - **Match:** go on.
   - **Close match:** "Did you mean Anna Kowalska-Nowak?"
   - **No match:** a clear warning. The customer may still pay, but must confirm on purpose. That confirmation is kept as evidence.
   - **Check not possible:** the other bank did not answer, or is not in the scheme.

**Direction 2, they ask (another bank's customer pays a Nostro customer):**
1. Another bank asks: "Does IBAN PL61 … belong to Jan Kowalski?"
2. `vop-service` looks in its own directory (IBAN → account holder names) and answers within 1 second.

**Inside Nostro** (a Nostro customer pays another Nostro customer): the same check, without the network.

## How it works with the services we already have

```mermaid
flowchart LR
  app([App]) --> pay[payment-service<br/>Java]
  pay -- "1. check the payee<br/>before SCA" --> vop[vop-service<br/>Node.js]
  vop -- "2. ask the payee's bank<br/>(through the RVM)" --> rvm([RVM and other banks<br/>played by the rail-simulator])
  other([Another bank]) -- "3. is this IBAN Jan's?" --> vop
  acc[account-service] -. "bank account opened / closed" .-> vop
  cus[customer-service] -. "name changed" .-> vop
  vop --> dir[(holder directory<br/>IBAN → names)]
  vop --> log[(check log<br/>append-only)]
  vop -. "result as a risk signal" .-> fraud[compliance / fraud checks]
  vop -. "audit events" .-> audit[audit trail FR-13]
```

| Existing part | How it connects | Why it matters |
|---|---|---|
| `payment-service` (Java) | Calls the check before SCA. It stores which result the customer saw and what they confirmed. | The customer decides with the facts. The bank can prove it warned them (PSR liability). |
| `account-service` | Tells `vop-service` which IBAN is open or closed: by API first, by events later. | A closed account must never get a "match". |
| `customer-service` | Tells `vop-service` the legal name, and when it changes. | A stale name gives wrong answers. |
| Holder directory (inside `vop-service`) | Its own copy: IBAN → names. | It must answer in 1 second even when `account-service` is slow. Other banks' traffic must never hit `account-service`. This is a **planned denormalization**: a real case of the concept the owner wants to experience. |
| Audit trail (FR-13) | Every check and every answer is written, append-only. | Evidence for disputes and the regulator. |
| Market cells (FR-12) | One `vop-service` per cell. Names are personal data and stay in their market. | A DE cell (euro area) needs it from day one. PL needs it from July 2027. |
| Market profile (NST-33) | Says which schemes are on in this cell: data, not an `if`. | One code for all markets (NFR-10). |
| Fraud checks (compliance, blueprint AI-5) | Read the result as one risk signal. | Blueprint §15 already counts a "VoP mismatch" as a scam signal. |
| `rail-simulator` (T35) | Plays the RVM and other banks: match, close match, no match, slow, or no answer. | We can test without a real network. |
| Platform contracts | The standard error with `NOS` codes plus own `VOP` codes, `traceId`, OpenAPI. | Same as every Nostro service. |

Our own rule from the multi-market design shows up again: **a timeout is not a "no"** (BR-12.8). If the other bank does not answer in time, the result is "check not possible", never "no match".

## Traps (real ones)

1. **Name harvesting.** Someone sends 10,000 IBANs to learn whose they are. Limit the rate per asking bank, alert on strange patterns, and never return a name with "no match".
2. **Too strict or too loose.** Too strict scares honest customers and floods support. Too loose lets fraud through. Keep a test set of real-looking names and measure every change.
3. **Name variants:** `ł`→`l`, `ü`→`ue` or `u`, word order ("Kowalski Jan"), initials ("J. Kowalski"), legal forms ("sp. z o.o.", "GmbH").
4. **Joint accounts:** a match on any holder counts. Show only that holder's name (GDPR).
5. **A stale directory:** a renamed customer or a closed account must reach the directory fast. A wrong "match" is worse than "check not possible".
6. **Names in logs:** never (NFR-8). The check log is protected and kept only as long as its retention rule says.
7. **Business payments:** companies can be checked by VAT number instead of name. The law lets them opt out when they send many payments in one file.

## Version 1: what is in, what is out

**In:**
- The matching rules, with a test set (match, close match, no match).
- "They ask" API (another bank asks Nostro) and "we ask" API (for `payment-service`).
- A simulator of the RVM and other banks (inside the `rail-simulator` idea).
- The holder directory, filled from a seed file until `account-service` exists.
- The check log, rate limits, the standard error shape, `traceId`, Docker Compose.

**Out (later):**
- The real EPC network and its certificates (simulated in v1).
- VAT-number checks, bulk files, opt-out for companies.
- The złoty scheme (when the Polish law and its rules exist).
- Saved payees and "trusted payees".

## Phase plan

| Step | What | Needs first | When |
|---|---|---|---|
| V1 | Matching rules and test set, both APIs, simulator, directory from a seed file, check log, rate limits | Nothing | Now |
| V2 | Directory from `account-service` and `customer-service` (by API) | Those two services | With `account-service` |
| V3 | `payment-service` calls the check before SCA; "no match" needs a confirm on purpose | `payment-service` | Stages 3–4 |
| V4 | Directory kept fresh by events (outbox → Kafka) | FR-10 | Phase 2 |
| V5 | One `vop-service` per cell; the market profile turns schemes on | E6 cells | Phase 3 |
| V6 | Companies: VAT number, bulk, opt-out | V3 | Later |
| PLN | The złoty scheme | The Polish law | About 2028 |

## The next Node.js services (consistent growth)

Each one reads what the one before it built:

1. **`account-service`** (planned, FRD §2.7): the base. Every service below reads it.
2. **`vop-service`** (this page): reads `account-service` and customer names.
3. **`document-service`**: monthly statements and the yearly fee statement as PDF files that never change, account confirmation letters, contract changes. It reads the ledger statement (NST-19) and `account-service`. It keeps files in an archive that blocks changes. `notification-service` tells the customer that a document is ready. One template per market: data, not code.
4. **`open-banking-service`**: the PSD2 API (PolishAPI in Poland, Berlin Group in Germany). It covers consents, account information, payment start (through `payment-service`), and "are there enough funds?" checks. It checks the certificates of third-party apps. It needs Keycloak (SCA) and `payment-service`.

On the Java side, the analysis found one gap: **`pricing-service`** (plans and fees). It decides money, so it is Java. `document-service` needs its data for the yearly fee statement.

## Why this is not a patch

1. **One rule decides the language** of every future service (money → Java; check, show, talk → Node.js).
2. **Every new service uses the same contracts:** the standard error, `traceId`, OpenAPI, idempotency where it changes state, audit events, one copy per cell, rules in the market profile.
3. **Each service closes a real legal duty**, with a source below.
4. **Each new Node.js service builds on the one before it.**

## What the team learns from `vop-service`

- **Denormalization on purpose:** the holder directory, and how to keep a copy fresh.
- **Speed under someone else's traffic:** a 1-second target when other banks decide the load (lab NST-37).
- **Failure drill:** the other bank is slow or down. A timeout is not a "no".
- **Security and privacy:** name harvesting, rate limits, GDPR.

## Decisions to take

| # | Decision | Recommendation |
|---|---|---|
| A | The rule: Java moves money; Node.js checks, shows and talks. | **Yes.** |
| B | `vop-service` is the Node.js developer's first own service. | **Yes.** |
| C | `document-service` and `open-banking-service` come next, in that order, when their inputs exist. | **Yes.** No tickets yet. |
| D | `pricing-service` is added to the Java plan (after Phase 1). | **Yes.** |
| E | Agshin (as BA, with Claude) writes a short `vop-service` FRD before any ticket. | **Yes.** |

## Open questions

- Who builds `account-service`: the Java team, or the Node.js developer before `vop-service`? (See the earlier page.)
- Which test names go into the matching test set (Polish, German, companies)?
- How long is the check log kept? (A retention rule, like BR-13.4.)

## Sources

- ECB, Instant Payments Regulation, dates by country group: https://www.ecb.europa.eu/paym/retail/instant_payments/html/instant_payments_regulation.pl.html
- Worldline, the IPR for non-euro countries (Poland named): https://worldline.com/en/home/main-navigation/resources/blogs/2025/instant-payments-regulation-a-key-development-for-non-eurozone-eu-countries
- European Parliament, the PSR/PSD3 deal (November 2025): https://www.europarl.europa.eu/news/en/press-room/20251121IPR31540/payment-services-deal-more-protection-from-online-fraud-and-hidden-fees
- Taylor Wessing, summary of the PSR deal: https://www.taylorwessing.com/en/insights-and-events/insights/2025/11/eu-lawmakers-strike-a-deal-on-payments-reforms
- Worldline, the released VoP rulebook (5 seconds at most, 1 second preferred; match, close match, no match): https://worldline.com/en/home/main-navigation/resources/blogs/2024/navigating-the-new-verification-of-payee-rulebook
- Worldline, VoP live in the euro area (61% / 25% / 14%): https://worldline.com/en/home/main-navigation/resources/blogs/2025/verification-of-payee-is-now-live-in-the-eurozone
- Worldline, why name matching is hard: https://worldline.com/en/home/main-navigation/resources/blogs/2025/verification-of-payee-what-makes-name-matching-so-complex
- EPC, VoP inter-PSP API specification: https://www.europeanpaymentscouncil.eu/sites/default/files/kb/file/2025-05/EPC103-24%20v1.0.1%20VOP%20API%20Specifications.pdf
- KIR and ZBP, VoP in Poland: https://www.kir.pl/en/news/poles-see-vop-as-additional-protection-against-transfer-errors-and-fraud-findings-from-a-kir-and-zbp-survey,1800
- ZBP, "Nowa architektura rynku płatności" (April 2026): https://konferencje.bank.pl/wp-content/uploads/2026/04/Nowa-architektura-rynku-platnosci-K.Urbanska-ZBP.pdf
- PKO Bank Polski, VoP for euro transfers: https://www.pkobp.pl/media/aktualnosci/produktowe/pko-bank-polski-jako-pierwszy-w-polsce-umozliwia-firmom-weryfikacje-odbiorcy-przelewu-w-euro
- UK Finance, Confirmation of Payee so far: https://www.ukfinance.org.uk/news-and-insight/blogs/confirmation-payee-journey-so-far
- PSD2 Art. 57–58 (text): https://legislation.gov.uk/eudr/2015/2366/article/58/adopted
- Polish payment services act, yearly fee statement (Art. 32b): https://lexlege.pl/ustawa-o-uslugach-platniczych/art-32b/
- PolishAPI specification: https://docs.polishapi.org/files/ver2.0/PolishAPI-spec-v2.0-EN.pdf
- EBA Q&A on the PSD2 access interface (RTS Art. 31): https://eba.europa.eu/single-rule-book-qa/qna/view/publicId/2023_6752
- BIAN Service Landscape: https://bian.org/deliverables/service-landscape/
- Monzo, about 3,000 services (InfoQ, 2026): https://infoq.com/news/2026/03/shipping-monzo/
- Neo Financial, TypeScript and Fastify in all services: https://openjsf.org/blog/openjs-in-action-theres-open-source-in-your-credit-card-with-neo-financial
- PayPal, Node.js at PayPal: https://medium.com/paypal-engineering/node-js-at-paypal-4e2d1d08ce4f
