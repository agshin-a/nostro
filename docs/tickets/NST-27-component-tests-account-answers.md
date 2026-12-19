# NST-27 · Component tests: the good answers and the conflicts

- **Old ID:** LED-027
- **Epic:** E1 Accounts (FR-1, FR-5)
- **Type:** Task
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-26 (same test setup)
- **FRD:** FR-1 (BR-1.5, BR-1.6), FR-5, §8.4.1, §8.4.2
- **Part of:** NST-24 (split)

## Business requirement

`account-service` depends on three things from `POST /accounts` and `GET /accounts/{code}`: the **status** (`201` new, `200` retry, `409` conflict, `404` unknown), the **body**, and the **header** on the balance read. If a change breaks one of them, a customer sees a wrong balance or an error.

The service tests prove the logic. These tests prove the **HTTP side**: the controller picks the right status from the result, and the handler makes the right JSON.

## What to test

The service is replaced by a mock that returns a ready result or throws a ready exception.

| Call | The service returns or throws | Expected |
|---|---|---|
| `POST /accounts`, new | result with `created = true` | `201`, body with code, type, `normalSide`, currency, balance `"0.00"`, `createdAt` |
| `POST /accounts`, same again | result with `created = false` | `200`, the same body |
| `POST /accounts`, different type | `AccountCodeConflictException` with `TYPE_DIFFERS` | `409 LDG2003`, one item |
| `POST /accounts`, different type and currency | the exception with both words | `409 LDG2003`, two items, `TYPE_DIFFERS` first |
| `GET /accounts/CUST:A:AVAILABLE` | an account | `200`, body, header `Cache-Control: no-store` |
| `GET /accounts/CUST:X:AVAILABLE` | `AccountNotFoundException` | `404 LDG3001`, `target` `account:CUST:X:AVAILABLE`, `violation` `ACCOUNT_NOT_FOUND` |

## Acceptance criteria
- [ ] One test for each row.
- [ ] The `409` tests check the **exact** `violation` words and their order.
- [ ] The `GET` test checks the header, and that a code with `:` in the path reaches the service unchanged.
- [ ] Each test was seen red once.
- [ ] `./mvnw test` is green.

## For the developer
- The `createdAt` and `readAt` times change on every call. Check that they exist, not their value.
- The message texts live in `ValidationMessages.properties`. In the test, write the expected text as a literal, so a changed text is noticed.
