# NST-42 · `kyc-service` with a stub adapter

- **Old ID:** NOS-005
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-40
- **FRD:** FRD §1.5, blueprint §13 (AML, KYC)

## Business requirement

Before a customer may use limits above a small amount, the bank must know who they are (KYC). The check is done by a vendor. We must be able to develop and test without a real vendor.

## Rules
- Port `KycProvider` (interface) with two adapters: `StubKycProvider` (default, local) and, later, a vendor sandbox. The profile picks one.
- Levels `0`, `1`, `2`. The stub returns a level from the customer id (a documented rule), so tests are predictable.
- The service stores the **result** (level, time, provider), never the document images.
- No personal data in logs (NFR-8).

## Acceptance criteria
- [ ] Customer `kyc-test-2` gets level 2 from the stub. Unknown customers get level 0.
- [ ] Replacing the stub with another adapter changes no other class.
- [ ] No name and no document number in the logs.

## For the developer
- This is the **ports and adapters** pattern. Say in one sentence what the port protects you from.
