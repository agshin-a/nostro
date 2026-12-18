# NST-40 · `compliance-service` and the `ComplianceRules` strategy

- **Old ID:** NOS-003
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-21, NST-33
- **FRD:** FRD §1.5 (design rules 1 and 2)

## Business requirement

Every country has its own rules about who may pay what. Those rules must live in **one place**, so the core never gets a country `if`. `payment-service` asks the compliance service before it posts to the ledger.

## Rules
- New service `compliance-service` (Spring Boot, Maven, own port, standard error shape). It runs **in each cell**, because it reads customer data.
- `interface ComplianceRules { ComplianceResult check(PaymentRequest p); }`, one Spring bean per market (`@Component("PL")`, `@Component("DE")`). Spring injects `Map<String, ComplianceRules>`. The **market code of the cell's profile** (NST-33) picks the bean. The request carries no market.
- Use a strategy class only where the **logic** differs (a cut-off time, a holiday calendar, an extra check). A different limit is data (NST-41).
- A profile with an unknown market stops the service at start, never a silent default.
- The first two rules: PL and DE with a different maximum amount in code (placeholder), to be replaced by NST-41.

## Acceptance criteria
- [ ] Started with profile `pl`, `POST /api/v1/compliance/checks` uses the PL strategy; with profile `de`, the DE strategy.
- [ ] A new market is a new class. No change in the code that picks it.
- [ ] A profile with an unknown market fails at start.
- [ ] Unit test per strategy, and one test for the picking.

## For the developer
- Name the problem the pattern solves and what it costs (an extra class per market). Is it worth it for a limit? (No: NST-41.)
- Think: the same build runs in every cell, and each cell uses one strategy. Why is the `Map` still worth it?
