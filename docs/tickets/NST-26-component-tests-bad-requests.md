# NST-26 · Component tests: a bad request gets the right `400`

- **Old ID:** LED-026
- **Epic:** E1 Accounts (FR-1)
- **Type:** Task
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-8 (merged)
- **FRD:** FR-1 (AC-1.4 to AC-1.7), §8.3
- **Part of:** NST-24 (split)

## Business requirement

When the caller sends a wrong request, the ledger must say clearly **what** is wrong: the right status, the right error `code`, and one item per wrong field. The caller's code reads these values to decide what to do, so they are a promise.

Only a test of the whole web layer (the request goes in as JSON, the answer comes out as JSON) can check this. A plain unit test cannot see the status, the JSON shape or the handler.

## What to test

`POST /api/v1/accounts`, with the service **replaced by a mock**. In every case the service is **never called**: nothing is saved.

| Request | Status and `code` | Item in `details` (`target`, `violation`) |
|---|---|---|
| currency `XYZ` (AC-1.4) | `400 LDG1001` | `body:currency`, `UNKNOWN_VALUE` |
| type `SAVINGS` (AC-1.5) | `400 NOS1000` | `body:type`, `NOT_ONE_OF` |
| type missing (AC-1.5) | `400 NOS1000` | `body:type`, `REQUIRED` |
| `CUST:1:AVAILABLE` with `allowNegative: true` (AC-1.6) | `400 NOS1000` | `body:allowNegative`, `INVALID_COMBINATION` |
| code `cust 123` (AC-1.7) | `400 NOS1000` | `body:code`, `INVALID_FORMAT` |
| code of 101 characters, with a space and lower case | `400 NOS1000` | **one** item: `body:code`, `TOO_LONG` |
| empty body `{}` | `400 NOS1000`, not `500` | three items: `code`, `type`, `currency`, all `REQUIRED` |

Answer shape (example for the first row):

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

## Acceptance criteria
- [ ] One test for each row of the table.
- [ ] Each test checks status, `code`, `category`, `target` and `violation`, and that the service was never called.
- [ ] A test that fails because the code is wrong is **not** fixed here. Write it down in the ticket and keep the test (it is red on purpose). The fix is NST-28.
- [ ] `./mvnw test` runs the passing ones green.

## For the developer
- Spring Boot 4.1 moved the web test support into its own starter. The `pom.xml` has no `MockMvc` support yet. Find out which dependency gives it, and what replaces `@MockBean`.
- The order of items in `details` is **not promised**. Do not depend on it when a case has several items.
- Row 4 may already fail: the check is a method, and the field name in the error may be the method's name. If so, that is a finding, not a mistake in your test.
