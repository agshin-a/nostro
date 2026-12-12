# LED-009 · FR-1: create an account (main path)

- **Epic:** E1 Accounts (FR-1)
- **Type:** Story
- **Status:** 🔨 In progress (code, proof by hand and service tests done 2026-11-10; commit and pull request open)
- **Assignee:** Agshin
- **Depends on:** LED-006 ✅
- **FRD:** FR-1 (BR-1.2, BR-1.3, BR-1.8, AC-1.1), §8.4.1, §2.8 (money), mentor context §4 (`JdbcClient`)
- **Agreed 2026-11-07:** this ticket is the **main path** only. The extras come in their own tickets (see "Out of scope").

## Business requirement

When a customer opens a bank account, `account-service` must ask the ledger to make a new, empty ledger account for that customer's money. The business needs three things:

1. The account **exists** in the ledger and **starts at 0**.
2. The ledger **answers with what it made**, so the caller knows the account is ready and can use it.
3. The ledger **never loses** the account. It is saved in the database and is never deleted (BR-1.8).

Without this, no money can be moved: every entry needs accounts to move money between.

## Story

As `account-service`, I want to create a ledger account with `POST /api/v1/accounts` and get the account back, so that I know it exists and starts at 0.

## Scope

- **In:** a valid request creates a new account and answers `201` with the account and a `Location` header. The row is saved in the `account` table.
- **Out of scope (own tickets):**
  - bad input: a wrong currency, an unknown type, the `CUST:` rule, the code pattern → **LED-008**
  - the same request sent twice, and the same code with different data → **LED-010**
  - broken JSON, wrong method, unknown URL, unexpected failure → **LED-023**
  - the real `traceId` in the answer → **LED-007**

> **Known gap until LED-010:** if the code already exists, the database refuses the second row and the caller gets a `500`. That is acceptable while we build, **not** before a real caller uses this endpoint. LED-010 is a blocker for "ready to use".

## Business rules (from the FRD, not copied)

- **BR-1.2** The normal side (debit or credit) comes from the type. The caller does not send it. (FRD §2.4 has the table.)
- **BR-1.3** A new account starts with balance 0.
- **BR-1.8** Accounts are never deleted. This ticket adds no delete.
- `allowNegative` missing means `false`.
- `createdBy` is `"system"` for now. A real user comes with security.
- Money is a whole number inside (minor units) and a **string** on the wire (FRD §2.8).

## Work for the developer

Do these in order. Each is small. Tick them as you go.

1. [ ] **The answer.** Write `AccountResponse` (record, `dto/`) and the small money record inside it. Field list from FR-1 "Output". Mentor reviews it first.
2. [ ] **The layers.** Decide what the controller, the service and the repository may do, and what each may **not** do. Say it in one sentence each.
3. [ ] **The repository** (`JdbcClient`, plain SQL): one `INSERT` into `account`. No JPA.
4. [ ] **The service:** build the `Account` from the request: new id (UUID made by the app), balance 0, `createdAt` now, `createdBy` `"system"`, `allowNegative` default. Work out the normal side from the type.
5. [ ] **Convert the request.** `CreateAccountRequest` has `type` and `currency` as `String`. Turn them into `AccountType` and `Currency`. A bad value is LED-008's job: for now it may fail.
6. [ ] **The controller:** call the service, answer `201` with the `AccountResponse`. The `Location` header is **deferred** (owner's decision, 2026-11-09): the caller chose the `code`, so it can build the address itself. Add it when a caller needs it.
7. [ ] **Money to string:** balance `0` becomes `"0.00"` for PLN. The number of decimals comes from the currency, not from a fixed `2`.
8. [ ] **Prove it** with real requests (see "Proof"), and look in the table with `psql`.
9. [x] **Tests:** `AccountServiceTest`: `liabilityAccountHasCreditNormalSide`, `assetAccountHasDebitNormalSide`, `newPlnAccountHasBalanceZeroWithTwoDecimals`, `allowNegativeIsFalseWhenNotSent`, `newAccountIsSaved` (captor: id and time set). **No controller test** (owner's decision 2026-11-10): `201` and the body are covered by the component test of `POST /api/v1/accounts` later. **No JPY test** (owner's decision): AC-9.6 checked by hand, the answer showed `"value": "0"`.
10. [ ] **Commit** in topics with `LED-009:` messages. One pull request.

## Acceptance criteria

The numbers come from the FRD. The ones marked *extra* are added by this ticket, because the FRD criterion alone does not say how to check each part.

| ID | Given | When | Then |
|---|---|---|---|
| AC-1.1 | No account `CUST:123:AVAILABLE` | `POST /api/v1/accounts` with `code` `CUST:123:AVAILABLE`, `type` `LIABILITY`, `currency` `PLN` | `201`; balance `"0.00"`; normal side `CREDIT`; allow negative `false` |
| AC-9.1 *extra* | Same as above | The request succeeds | The body has exactly: `code`, `type`, `normalSide`, `currency`, `allowNegative`, `balance` (`value` as string, `currency`), `createdAt` |
| AC-9.2 *extra* | Same as above | The request succeeds | ~~The `Location` header is `/api/v1/accounts/CUST:123:AVAILABLE`~~ **Deferred 2026-11-09** (owner). The FRD §8.4.1 still lists it; change the FRD with a history row if it stays out for good |
| AC-9.3 *extra* | Same as above | The request succeeds | One new row is in `account`: balance `0`, `created_by` `system`, `created_at` is set |
| AC-9.4 *extra* | The request has no `allowNegative` | It is sent | The account has `allowNegative` `false` |
| AC-9.5 *extra* | A type `ASSET` | It is sent | `normalSide` is `DEBIT` (the other side of the table, so we know the rule is not hard-coded) |
| AC-9.6 *extra* | Currency `JPY` | It is sent | Balance is `"0"`, not `"0.00"` (JPY has 0 decimals) |

## Response mapping: every case of this endpoint and who handles it

This is the full picture of `POST /api/v1/accounts`, so nobody forgets a case. The grey rows are **not** done here.

| Case | HTTP | `code` | FRD criterion | Ticket |
|---|---|---|---|---|
| New account created | `201` | none | AC-1.1 | **LED-009** (this) |
| Required field blank or missing | `400` | `NOS1000` | AC-1.5 | done in LED-006 (`@NotBlank`); the rest in LED-008 |
| Unknown type (for example `SAVINGS`) | `400` | `NOS1000` | AC-1.5 | LED-008 |
| `CUST:` code with allow negative `true` | `400` | `NOS1000` | AC-1.6 | LED-008 |
| Bad code pattern (`cust 123`) | `400` | `NOS1000` | AC-1.7 | LED-008 |
| Not an ISO currency (`XYZ`) | `400` | `LDG1001` | AC-1.4 | LED-008 |
| Same request again (same type and currency) | `200` | none | AC-1.2 | LED-010 |
| Same code, different type or currency | `409` | `LDG2003` | AC-1.3 | LED-010 |
| Two parallel requests, same new code | one `201`, the other `200`, one row | none | BR-1.1 | LED-010 |
| Broken JSON | `400` | `NOS1001` | — | LED-023 |
| Wrong method (`GET /accounts`) | `405` | `NOS1002` | — | LED-023 |
| Body is not JSON | `415` | `NOS1003` | — | LED-023 |
| Unknown URL | `404` | `NOS3001` | — | LED-023 |
| Unexpected failure | `500` | `NOS4001` | — | LED-023 |
| Database is down | `503` | `NOS4002` | — | later (its own ticket) |

## Proof (what the mentor looks at)

1. `POST` with a valid body gives `201`, the body and the `Location` header (copy the whole answer).
2. The row in the table: `SELECT * FROM account;` in `psql`, copied.
3. The same request for `ASSET` and for `JPY` (AC-9.5, AC-9.6).
4. The test names and a green build. ✅ 5 tests green with `./mvnw test` (2026-11-10).

**Proof status 2026-11-10:** 1–3 done by hand (Postman and `psql`; JPY answer `"0"`). AC-9.6 has no automated test; AC-9.2 is deferred.

## Notes for the developer

- Hints, no code. Ask for the next level if you are stuck.
- **Layers:** the controller should not know SQL. The repository should not know HTTP. Where does "work out the normal side" belong?
- **The id:** the app makes the UUID (decision 2026-11-05), not the database.
- **Money:** `java.util.Currency` knows the number of decimals. Look for a method with "fraction digits" in its name.
- **`Location`:** `ResponseEntity.created(...)` takes a URI. Think about the `:` characters in `CUST:123:AVAILABLE`: is the URI still valid?
- **Production tip:** the SQL string never gets the request values glued in. Use the placeholders of `JdbcClient`.
