# NST-13 · FR-2: check the entry request before any database work

- **Old ID:** LED-013
- **Epic:** E3 Post an entry (FR-2)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-12
- **FRD:** FR-2 request checks (BR-2.1 to BR-2.6), §8.4.4

## Story
As the payment service, I want a broken entry refused before any database work, so that the ledger spends no time on bad requests.

## Business requirement
A caller (for example the payment service) sends a journal entry. The ledger must refuse a broken entry before it touches the database, so no time is spent on bad requests. Every rule below can be checked on the request alone.

## Rules
- **BR-2.1 At least 2 postings.** Money always leaves one account and arrives in another. Example: only `D Anna 30.00 PLN` → refused.
- **BR-2.2 Every amount is greater than 0.** The side (`D` or `C`) gives the direction, never a minus sign. Example: `"0.00"` or `"-5.00"` → refused.
- **BR-2.3 Exactly the currency's decimals, and a real ISO 4217 currency.** Example: PLN has 2 decimals, so `"12.345"` → refused; currency `"XYZ"` → refused.
- **BR-2.4 Balanced per currency: debits = credits.** The money that leaves accounts must equal the money that arrives. Example: `D Anna 30.00 PLN, C Bob 30.00 PLN` → accepted. `D Anna 30.00 PLN, C Bob 29.00 PLN` → refused, 1.00 PLN vanished. Each currency is checked on its own: `D 100 PLN, C 100 EUR` → refused. This error is about the whole entry, not one field.
- **BR-2.5 Business type is `DEPOSIT`, `TRANSFER_INTERNAL` or `FEE`.** `REVERSAL` is refused here; only the reversal endpoint creates reversals (NST-18).
- **BR-2.6 Effective date is not in the future.** Example: tomorrow → refused; today or earlier → accepted.

## Acceptance criteria
- [ ] AC-2.3 one posting: `400 VALIDATION_FAILED`.
- [ ] AC-2.4 amount `0.00` or `-5.00`: `400`.
- [ ] AC-2.5 `"12.345"` in PLN: `400`.
- [ ] AC-2.6 D 3000, C 2900: `422 UNBALANCED_ENTRY`.
- [ ] AC-2.14 type `REVERSAL`: `400`.
- [ ] AC-2.15 date tomorrow: `400`.
- [ ] Nothing is saved on any of these.

## Notes for the developer
- Mentor will ask first: which of these need the database, and which need only the request? Only the request-only checks belong here; the database checks are NST-15, NST-31, NST-32 and NST-30.
- Money in the request is a string. Converting it to minor units is a small trap: say why `double` is forbidden (NFR-2).
