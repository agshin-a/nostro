# NST-8 · FR-1: check the create-account request

- **Old ID:** LED-008
- **Epic:** E1 Accounts (FR-1)
- **Type:** Story
- **Status:** 🔍 In review (code merged 2026-11-17, PR #3; all checks proven by hand with real requests; automated tests are in NST-24; box "Nothing is saved" is proven there)
- **Assignee:** Agshin
- **Depends on:** NST-9 ✅ (merged, PR #2)
- **FRD:** FR-1, §8.4.1, §8.3 (the violation list and its messages, FRD v1.6)

## Story
As the account service, I want a bad create-account request refused at the door, so that nothing wrong reaches the database.

## Rules
- BR-1.1 code: capital letters, digits, `:`, `_`, `-` only; at most 100 characters.
- BR-1.4 currency must be a real ISO 4217 code.
- BR-1.7 a `CUST:...` code must not allow negative.
- `type` must be one of the five types.

## Acceptance criteria
- [x] AC-1.4 currency `XYZ` gives `400 LDG1001` (UNKNOWN_CURRENCY).
- [x] AC-1.5 type missing, or `SAVINGS`, gives `400 NOS1000` (VALIDATION_FAILED).
- [x] AC-1.6 `CUST:...` with allow negative = true gives `400 NOS1000`.
- [x] AC-1.7 code `cust 123` gives `400 NOS1000`.
- [x] code of 101 characters gives `400 NOS1000`; `details` has one item: `target` `body:code`, `violation` `TOO_LONG`, with the fixed message from FRD §8.3.
- [x] allow negative missing means `false` (`Boolean` in the record, default in the code).
- [ ] Nothing is saved on any of these.
- [x] Every `details` item uses a `violation` and the **fixed message** from the FRD §8.3 list. No developer text in an annotation.

## Violations used here (FRD §8.3)
- code has a bad character or a space (AC-1.7) → `INVALID_FORMAT`
- code blank or missing → `REQUIRED`
- code over 100 characters → `TOO_LONG` (message has `{max}`)
- type missing → `REQUIRED`; type `SAVINGS` → `NOT_ONE_OF` (message lists the five types; FRD v1.7). `type` stays a `String` in the request, so the error is `NOS1000`, not `NOS1001`. A generic `@ValidEnum(enumClass = ...)` checks it.
- currency `XYZ` → `UNKNOWN_VALUE` (the top-level code is `LDG1001`)
- `CUST:` code with allow negative = true (AC-1.6) → `INVALID_COMBINATION`
- one field breaks several rules → one item, the first of `REQUIRED`, `TOO_LONG`, `INVALID_FORMAT`

## Notes for the developer
- **Open point to settle FIRST (owner, 2026-11-08):** if several fields are wrong, which error `code` wins? Proposal: the specific code (`LDG1001`) wins when the currency is unknown; otherwise `NOS1000`; `details` lists every problem. Write the rule in FRD §8.3 and under AC-1.4 before coding. See mentor context §8.
- The currency check is planned as a custom validator (`@ValidCurrency`, `ConstraintValidator`), which runs at the `@Valid` step, before the controller.
- Some checks are one field (annotations). Some need two fields together (BR-1.7). Which tool fits each?
- Think: should `type` stay a `String` in the request, or become an enum? What does each choice do to the error message?
- **Messages are central (owner's decision, 2026-11-15).** The text of each violation lives in one messages file. The annotation carries a key, not a text. Bean Validation can fill `{max}` from the annotation. Remove the empty `message = ""` from `@Size`.
- `@Size` and `@Pattern` on `code`: `@Pattern` is written (`[A-Z0-9:_-]+`). `@Size` still needs its key. Check that the controller parameter has `@Valid`.
- **BR-1.7 check (decided 2026-11-15):** `@AssertTrue` on the method `isNegativeAllowedOnlyForBankAccount()` in the request record (violation `INVALID_COMBINATION`). Known cost: `target` is `body:negativeAllowedOnlyForBankAccount`, not `body:allowNegative`. Kept on purpose, because it is the simplest tool. If a real caller is confused, replace it with an own class-level annotation that points the error at `allowNegative`.
- **Currency (done):** `@ValidCurrency` with `CurrencyValidator` (uses `Currency.getAvailableCurrencies()`); the handler picks `LDG1001` when any field error comes from `ValidCurrency`.
- Open: AC-1.6 to AC-1.7 in the FRD (FR-1 table) have no row for the 101-character code yet. Add AC-1.8 there with a history row, or leave it only in this ticket.
