# NST-44 · Gateway: send each request to the customer's home market

- **Old ID:** NOS-007
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-43
- **FRD:** FRD §1.5, §4.4, BR-12.5

## Business requirement

The app does not know about cells. The gateway looks at who the customer is, finds their home market and sends the request to that cell. The client never says which market to use.

## Rules
- Spring Cloud Gateway (or a simple Spring service) in front of the two cells.
- The home market comes from a small **market directory**: customer id → home market, nothing else (no name, no address). Later it can be a claim in the Keycloak token. **Never** from a request field or a free header.
- The home market is set once at sign-up, from the residence that KYC verified (FRD A6).
- Unknown customer: a standard error.
- The gateway does not read ledger data.

## Acceptance criteria
- [ ] A customer of `PL` reaches the cell PL, a customer of `DE` the cell DE.
- [ ] A request that sends `market=DE` by itself for a PL customer is ignored.
- [ ] Unknown customer: standard error.

## For the developer
- Why is a client-chosen market a security hole? Give an example.
