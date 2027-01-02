# Architecture Decision Records (ADR)

An **ADR** is a one-page note about **one** important technical decision. It answers four questions: what was the problem, what did we choose, what else did we consider, and what does the choice cost us.

**Why we write them:** six months later someone asks "why did we do it this way?" Without an ADR, the answer is in somebody's head, or lost. With one, they open a page and read the reason. A new team member reads the ADRs to understand the system quickly.

## How a decision gets here

Business requirements say **what** the product must do (FRD, tickets). Architecture requirements say **how** it is built and how well: speed, safety, cost, and big technical choices (a new service, Kafka, a new language). An architecture change is reviewed before anyone builds it:

1. Someone writes the ADR with status **Proposed**: the need, 2–3 options, pros and cons, and a **fit check** (does it fit our product, our team, our cost and our current phase?).
2. The team discusses it (Agshin, Ramin, and the developer of the service concerned).
3. If the team agrees, the status becomes **Accepted**, with the date. If not, **Rejected**, with the reason.

## Rules

1. **One decision per ADR**, numbered: `ADR-001`, `ADR-002`, … File name: `ADR-008-money-minor-units.md`.
2. **Status:** Proposed → Accepted or Rejected. Later, maybe: Replaced by ADR-0NN.
3. **Never edit an accepted ADR.** If the decision changes, write a new ADR that says "Replaces ADR-008", and mark the old one "Replaced by ADR-0NN". The history stays visible.

## Template

```markdown
# ADR-0NN: <the decision in a few words>

- **Status:** Proposed
- **Date:** YYYY-MM-DD
- **Decided by:** (filled when Accepted)

## Problem
What hurts today, or what we need. One real case.

## Options
1. <option> — pros / cons
2. <option> — pros / cons
3. <option> — pros / cons

## Fit check
Does it fit our product, our team, our cost and our current phase?

## Decision
What we choose, and why.

## Costs
+ what we gain
− what we pay or must now always do
```

## Example (shortened)

```
ADR-008: Money as whole minor units

Status:   Proposed
Problem:  Money must be exact. With double, 0.1 + 0.2 = 0.30000000000000004.
Options:  1. double   2. BigDecimal   3. long in minor units
Decision: store a long in minor units (6900 = 69.00 zł),
          send it as a string in JSON ("69.00")
Costs:    + no rounding errors, fast
          − every amount needs its currency's decimals (PLN 2, JPY 0, BHD 3)
```

## ADRs to write

The blueprint (§17) lists the first ones: ADR-001 to ADR-010 (modular monolith, Java 25 + Spring Boot 4, the ledger as a separate service, Temporal, outbox + Kafka, Keycloak, hosting, money representation, card data out of PCI scope, the AI gateway). None is written yet.
