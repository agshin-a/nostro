# NST-25 · Unit tests for the three request checks

- **Old ID:** LED-025
- **Epic:** E1 Accounts (FR-1)
- **Type:** Task
- **Status:** ✅ Done (merged 2026-12-15, PR #10)
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-8 (merged)
- **FRD:** FR-1 (BR-1.1, BR-1.4, BR-1.7), §8.3
- **Part of:** NST-24 (split)

## Business requirement

A bad create-account request must never reach the database. A wrong account in the ledger is a wrong account in the bank, and accounts are never deleted (BR-1.8).

Three small checks guard the door. Each one answers only "valid or not". We found two crashes in them by hand (a missing value became a `500`). A unit test per check is the cheapest way to make sure it never happens again: no Spring, no database, runs in milliseconds.

## The three checks and what each must answer

**`CurrencyValidator`** (`@ValidCurrency`)

| Input | Valid? |
|---|---|
| `PLN`, `EUR` | yes |
| `XYZ`, `pln`, empty text | no |
| `null` | yes (a missing value is the job of `@NotBlank`) |

**`ValidEnumValidator`** (`@ValidEnum`, used for `AccountType`)

| Input | Valid? |
|---|---|
| `ASSET`, `LIABILITY`, `EQUITY`, `INCOME`, `EXPENSE` | yes |
| `SAVINGS`, `asset` | no |
| `null` | yes |

**BR-1.7**, method `isNegativeAllowedOnlyForBankAccount` in `CreateAccountRequest`

| `code` | `allowNegative` | Valid? |
|---|---|---|
| `CUST:1:AVAILABLE` | `true` | **no** |
| `CUST:1:AVAILABLE` | `false` | yes |
| `CUST:1:AVAILABLE` | `null` | yes (bug 1: this used to crash) |
| `BANK:SETTLEMENT` | `true` | yes |
| `null` | any | yes (bug 2: this used to crash) |

## Acceptance criteria
- [ ] Every row of the three tables is a test, with a name that says the case (for example `unknownCurrencyIsInvalid`).
- [ ] The tests use no Spring context and no database.
- [ ] Each test was seen **red** once (break the check on purpose, run, put it back).
- [ ] `./mvnw test` is green.

## For the developer
- `ValidEnumValidator` needs `initialize(...)` to be called, and it writes a message parameter into a Hibernate context. Which is simpler: call it by hand with mocks, or run the real Bean Validation `Validator` on a small object? Choose one and say why.
- The BR-1.7 method is not public. Look for a way to reach it that does not change the production code only for the test.
- `TestConstants` is for repeated input values. Put the expected results as literals in the assertions.
