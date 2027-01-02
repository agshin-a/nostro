# NST-23 · Common request errors in the standard shape

- **Old ID:** LED-023
- **Epic:** E1 Accounts (cross-cutting, used by every endpoint)
- **Type:** Task
- **Status:** 🔨 In progress (branch `NST-023`, started 2026-12-15)
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** NST-6
- **FRD:** §8.3 (codes `NOS1001`, `NOS1002`, `NOS1003`, `NOS3001`, `NOS4001`; body violations `UNREADABLE`, `WRONG_TYPE`, FRD v2.1)

## 1. Business requirement

Other Nostro services (`payment-service`, `account-service`) call the ledger. When something goes wrong, they read `error.code` and decide what to do: fix the request, use another method, retry later.

Some requests fail **before** they reach our code: broken JSON, a wrong method, an unknown URL. Today Spring answers those in its own shape, with no `error.code`.

**Goal:** every error from the ledger has the same shape, whoever produced it.

## 2. Which API

**All of them.** The fix lives in `GlobalExceptionHandler`, which serves every controller. Endpoints we add later get it for free.

We prove it on the two endpoints we have: `POST /api/v1/accounts` and `GET /api/v1/accounts/{code}`.

## 3. Before and after

**Before:** broken JSON to `POST /api/v1/accounts` gets Spring's default answer (roughly):

```json
HTTP/1.1 400 Bad Request

{ "timestamp": "2026-12-15T10:15:00.000+00:00",
  "status": 400,
  "error": "Bad Request",
  "path": "/api/v1/accounts" }
```

**After:** the standard shape:

```json
HTTP/1.1 400 Bad Request
Content-Type: application/json

{ "traceId": "placeholder",
  "timestamp": "2026-12-15T10:15:00Z",
  "error": {
    "status": "400",
    "code": "NOS1001",
    "category": "VALIDATION",
    "details": [
      { "target": "body",
        "violation": "UNREADABLE",
        "message": "The body is not plnWithTwoDecimalsIsValid JSON." } ] } }
```

`traceId` stays a placeholder until NST-7.

## 4. The cases

| #   | The caller sends                       | Example                                                 | Answer | `code`    | `details`         |
| --- | -------------------------------------- | ------------------------------------------------------- | ------ | --------- | ----------------- |
| 1   | A body that cannot be read             | see 4.1                                                 | `400`  | `NOS1001` | one item, see 4.1 |
| 2   | A known URL with the wrong method      | `DELETE /api/v1/accounts`                               | `405`  | `NOS1002` | `[]`              |
| 3   | A body that is not JSON                | `POST /api/v1/accounts` with `Content-Type: text/plain` | `415`  | `NOS1003` | `[]`              |
| 4   | An unknown URL                         | `GET /api/v1/nothing`                                   | `404`  | `NOS3001` | `[]`              |
| 5   | Anything that breaks inside the ledger | `POST /api/v1/accounts` while the database is stopped   | `500`  | `NOS4001` | `[]`              |

### 4.1 Case 1: three requests, one code

| The caller sends | `target` | `violation` | `message` |
|---|---|---|---|
| Broken JSON: `{"code": ` | `body` | `UNREADABLE` | `The body is not valid JSON.` |
| No body at all | `body` | `UNREADABLE` | `The body is not valid JSON.` |
| Wrong type: `{"code":"CUST:1:AVAILABLE","type":"LIABILITY","currency":"PLN","allowNegative":"yes"}` | `body:allowNegative` | `WRONG_TYPE` | `The value has the wrong type.` |

Why a detail here: the code alone does not say which field is wrong. Good APIs name the **field**, never the **value**.

### 4.2 Rules

- **Never send the parser's text** (for example `Cannot deserialize value of type java.lang.Boolean from String "yes"`). It shows a Java class name and the caller's value.
- **Case 4 vs `LDG3001`:** `GET /api/v1/accounts/CUST:X:AVAILABLE` is a known URL with an unknown account → `404 LDG3001`. `GET /api/v1/nothing` is an unknown URL → `404 NOS3001`.
- **Case 5:** the answer never shows the exception, a stack trace or SQL. The full error goes to the **log** (`log.error`), only the team reads it.

## 5. Acceptance criteria

- [ ] **AC-23.1a** Broken JSON → `400 NOS1001`, one detail `body` / `UNREADABLE`.
- [ ] **AC-23.1b** No body → `400 NOS1001`, one detail `body` / `UNREADABLE`.
- [ ] **AC-23.1c** `"allowNegative": "yes"` → `400 NOS1001`, one detail `body:allowNegative` / `WRONG_TYPE`; no `"yes"` and no Jackson text in the answer.
- [ ] **AC-23.2** Wrong method → `405 NOS1002`, `details: []`, and the header `Allow` lists the methods that work (for example `Allow: POST` for `DELETE /api/v1/accounts`). The HTTP standard (RFC 9110 §15.5.6) says a `405` **must** have it.
- [ ] **AC-23.3** Not JSON → `415 NOS1003`, `details: []`.
- [ ] **AC-23.4** Unknown URL → `404 NOS3001`, `details: []`.
- [x] **AC-23.5** Database stopped → `500 NOS4001`, `details: []`, nothing from the exception in the body; `ERROR Unexpected failure` with `CannotGetJdbcConnectionException` in the log. *(Proven 2026-12-15.)*
- [ ] **AC-23.6** Old answers unchanged: bad field `400 NOS1000`, unknown account `404 LDG3001`, conflict `409 LDG2003`.

## 6. Proof (for the reviewer)

1. Each request with `curl -i`, full answer copied into the PR.
2. Case 5: `docker compose stop postgres`, send a create request, copy the answer and the log line, `docker compose start postgres`.
3. `./mvnw test` green.

## 7. Know this first

### 7.1 Exception handlers

A request goes down: controller → service → repository. When something fails, an **exception** is thrown and flies back **up**. If no one catches it, Spring answers in its own shape.

An **exception handler** is a method that says: *"When this exception flies out of any controller, call me, I build the answer."*

| Annotation | Where | Meaning |
|---|---|---|
| `@ControllerAdvice` | on the class | "This class helps **all** controllers." |
| `@ExceptionHandler(X.class)` | on a method | "I take care of `X`." |

```
AccountService  → throws AccountNotFoundException
     ↑
Controller      → does not catch it
     ↑
Spring          → "who handles AccountNotFoundException?" → handleAccountNotFound(...)
                → 404 LDG3001 in our shape
```

Some exceptions are thrown by **Spring itself**, before your controller runs (broken JSON, wrong method, unknown URL). Spring still looks for a handler first, so the fix is the same.

**The closest match wins.** A handler for `Exception` (the parent of all) only gets what no more specific handler takes. That makes a catch-all safe.

### 7.2 The box inside the box (case 1)

`HttpMessageNotReadableException` is only the **outer box**. The real reason is inside: `ex.getCause()`.

```
HttpMessageNotReadableException     ← Spring: "I could not read the body"
   └── cause: Jackson's exception   ← Jackson: "here is exactly why"
```

| What happened | `ex.getCause()` |
|---|---|
| No body | most likely `null` (check it yourself) |
| Broken JSON | a Jackson **parse** exception |
| Wrong type | Jackson's **`MismatchedInputException`** (or its child `InvalidFormatException`) |

So: cause is a `MismatchedInputException` → `WRONG_TYPE`. Anything else → `UNREADABLE`.

**The field name:** `MismatchedInputException.getPath()` is a list of steps from the top of the JSON down to the bad value. Each step has a property name (`allowNegative`) or a list index (`1` in `postings[1]`). Join them → the `target`.

**`instanceof` with a variable:** `if (cause instanceof MismatchedInputException mismatch) { ... }` checks the type and gives you `mismatch`, ready to use.

## 8. Hints

- Find the real exception first: send the request and read the app log, or log `ex.getCause()` once.
- One handler at a time. Rebuild the container and run after each (`docker compose up -d --build ledger-service`).
- Spring Boot 4 uses **Jackson 3**: imports start with `tools.jackson...`, not `com.fasterxml.jackson...`.
- The two new messages go into `ValidationMessages.properties` (keys `UNREADABLE`, `WRONG_TYPE`).
- Keep `handleBrokenJson` short: put "which violation and which target" in one small private method.
- `Allow` header: `ex.getSupportedHttpMethods()` knows the methods, and `ResponseEntity` has `.allow(...)`. Your `errorAnswer` returns a finished `ResponseEntity`, so think about how the `405` handler can add one header to it.

## 9. Out of scope

- The real `traceId` → NST-7.
- Database down as `503 NOS4002` with `Retry-After` → later, its own ticket. Until then it is case 5.
- Automated tests for these answers → NST-26, NST-27.

## 10. Progress

- 2026-12-15: five handlers added; all eight handlers use one private method `errorAnswer(ErrorCode, List<ErrorDetail>)`; `@Slf4j` + `log.error` in the catch-all; AC-23.5 proven.
- 2026-12-15: owner's decision: `NOS1001` gets one detail item (FRD v2.1).
