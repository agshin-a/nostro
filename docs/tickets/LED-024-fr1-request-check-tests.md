# LED-024 · FR-1: automated tests for the create-account request checks

- **Epic:** E1 Accounts (FR-1)
- **Type:** Task
- **Status:** ⬜ To do
- **Depends on:** LED-008 (merged, PR #3)
- **FRD:** FR-1 (BR-1.1, BR-1.4, BR-1.7, AC-1.4 to AC-1.7), §8.3 (the violation list and its messages)

## Business requirement

A bad create-account request must **never** reach the database. A wrong account in the ledger is a wrong account in the bank, and accounts are never deleted (BR-1.8). So the checks at the door are a business promise, not a nice extra.

The promise must stay true when the code changes. A test is the only thing that tells us the day somebody breaks it. Without tests, a small change (a new annotation, a new handler) can quietly turn a clean `400` into a `500`, or let a bad request through. We found two such crashes by hand on 2026-11-17, so the risk is real.

## Story

As the developer, I want automated tests for every check of `POST /api/v1/accounts`, so that a later change cannot break the promise without a red build.

## Scope

- **In:** unit tests and component tests **inside `ledger-service`** (JUnit, Mockito, Spring tests).
- **Out of scope:** the end-to-end automation with Selenium, REST Assured and TestNG. It will be a separate application, built after the ledger service is finished.

## Business rules covered (the full text is in the FRD)

- **BR-1.1** The account `code` has only capital letters, digits, `:`, `_` and `-`, and at most 100 characters.
- **BR-1.4** The currency must be a real ISO 4217 code. `XYZ` is refused.
- **BR-1.7** A customer account (`CUST:...`) must not allow negative.
- The `type` is one of five: `ASSET`, `LIABILITY`, `EQUITY`, `INCOME`, `EXPENSE`.
- A missing `allowNegative` means `false`.
- **Error shape (FRD §8.3):** one item per wrong field. If one field breaks several rules, the item shows the first of `REQUIRED`, `TOO_LONG`, `INVALID_FORMAT`. If the currency is unknown, the code is `LDG1001`; otherwise `NOS1000`.

## Acceptance criteria

- [ ] `CurrencyValidator`: `PLN` is valid, `XYZ` is not, `null` is valid (a missing value is `@NotBlank`'s job).
- [ ] `ValidEnumValidator`: a real type is valid, `SAVINGS` is not, `null` is valid.
- [ ] BR-1.7: `CUST:` with `true` is refused. `CUST:` with `false`, and with `null`, is accepted (bug 1: `null` crashed). A `null` code returns `true` from this check (bug 2: `null` crashed).
- [ ] AC-1.4 to AC-1.7: the answer has the right status, code, `target` and `violation`.
- [ ] A 101-character code with a space and lower case gives **one** item for `code`: `TOO_LONG`.
- [ ] An empty body `{}` gives `NOS1000` with `REQUIRED` for `code`, `type` and `currency`, and **no** `500`.
- [ ] Nothing is saved on any of these (the repository is never called).

## Notes for the developer

- Which kind of test fits each check? One field with one annotation: a plain validator test. The whole answer: a component test with `MockMvc`.
- Hidden point to try: `VIOLATION_PRIORITY.indexOf(...)` gives `-1` for a violation that is not in the list (`NOT_ONE_OF`, `UNKNOWN_VALUE`, `INVALID_COMBINATION`). In a pile with several errors, `-1` wins over `REQUIRED`. Which request shows it? Write the test first, see it fail, then decide the fix.
- `@Size(min = 3, max = 3)` on `currency` has no message key yet. What `violation` does the answer show for `"US"`? (The LED-008 note said to remove the empty `message`.)
- Use `TestConstants` for repeated input values, and literals in the assertion, as agreed on 2026-11-10.
