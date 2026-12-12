# LED-029 · Only supported currencies are accepted

- **Epic:** E1 Accounts (FR-1)
- **Type:** Story
- **Status:** ⬜ To do (blocked: Agshin chooses the list, then the FRD changes)
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** LED-028
- **FRD:** FR-1 (BR-1.4), §2.8
- **Part of:** LED-024 (split)

## Business requirement

The bank handles real money in a short list of currencies. Today the check accepts **every** code Java knows, including codes that are not money for a bank account: `XXX` (no currency), `XAU` (gold), and old codes that no longer exist.

Some of them have no decimals at all (Java reports `-1`). Money is stored as whole minor units (`6900` = `69.00`), so a currency without decimals breaks every amount we write.

An account in a currency the bank does not support must be refused at the door, like `XYZ`.

## Rules
- **BR-1.4 (to change in the FRD first):** the currency must be one of the **supported** currencies. The list is a business decision.
- Proposed starting list, Agshin decides: `PLN`, `EUR`, `USD`, `GBP`, `JPY`, `BHD`. It covers the three decimal cases of FRD §2.8: 2 (PLN), 0 (JPY), 3 (BHD).
- The list lives in configuration (`application.yml`), not in a Java `if`. Adding a currency is a config change.

## The answer

Currency `XXX` (or `XAU`):

```json
{ "traceId": "placeholder",
  "timestamp": "2026-12-11T10:15:00Z",
  "error": {
    "status": "400",
    "code": "LDG1001",
    "category": "VALIDATION",
    "details": [
      { "target": "body:currency",
        "violation": "UNKNOWN_VALUE",
        "message": "The value is not one of the allowed values." } ] } }
```

Same as `XYZ` today. No new error code.

## Acceptance criteria
- [ ] `XXX`, `XAU` and `XYZ` give `400 LDG1001`.
- [ ] Every currency in the list is accepted, and `Balance.of` gives the right decimals for each (`"0.00"`, `"0"`, `"0.000"`).
- [ ] The list is read from configuration. Removing a currency there makes it refused.
- [ ] FRD BR-1.4 and AC-1.4 are updated, with a row in the change history.

## For the developer
- FRD first. Do not start the code before Agshin has chosen the list.
- A validator that reads configuration needs a Spring bean. Think about how `CurrencyValidator` gets the list.
- The unit tests of LED-025 for `CurrencyValidator` change here: which of their cases are now different?
