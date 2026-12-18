# NST-36 · API docs from code with OpenAPI

- **Old ID:** LED-036
- **Epic:** E1 Accounts (cross-cutting, used by every endpoint)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-23 (all error answers exist)
- **FRD:** §8.3 (error codes), §8.4 (endpoints)

## 1. Business requirement

Other teams call the ledger: `payment-service`, `account-service`, later the gateway. Their developers must know, **without asking us**:
- which endpoints exist, and what to send
- what comes back when it works
- which error codes can come back, and what each one means

Today this lives only in our FRD. The FRD is a document, and documents drift away from the code. The callers need a **contract** that comes from the code itself, so it is always true.

**Goal:** the running ledger publishes its own API description (OpenAPI), and a page where people can read and try it (Swagger UI).

## 2. Which API

All endpoints. Today:
- `POST /api/v1/accounts`
- `GET /api/v1/accounts/{code}`

Every endpoint we add later must appear automatically, with its own answers.

## 3. What you will see

**The page:** open `http://localhost:8080/swagger-ui.html` in the browser:

```
Ledger Service API  v1
──────────────────────────────────────────────
Accounts
  POST  /api/v1/accounts            Create an account
  GET   /api/v1/accounts/{code}     Get an account and its balance
──────────────────────────────────────────────
▼ POST /api/v1/accounts
   Request body  CreateAccountRequest  { code, type, currency, allowNegative }
   Responses
     201  Account created
     200  The same account already existed (safe retry)
     400  NOS1000 a field is wrong · NOS1001 the body cannot be read · LDG1001 unknown currency
     409  LDG2003 the code exists with a different type or currency
     415  NOS1003 the body is not JSON
     500  NOS4001 unexpected failure, retry later
   [ Try it out ]
```

**The contract, as JSON:** `http://localhost:8080/v3/api-docs`. A part of it:

```json
"/api/v1/accounts": {
  "post": {
    "summary": "Create an account",
    "responses": {
      "201": { "description": "Account created" },
      "409": { "description": "LDG2003: the code exists with a different type or currency",
               "content": { "application/json": { "schema": { "$ref": "#/components/schemas/ErrorResponse" } } } }
    } } }
```

Another team can generate its client code from this JSON.

## 4. Acceptance criteria

- [ ] **AC-36.1** `GET /v3/api-docs` returns the OpenAPI JSON with both endpoints.
- [ ] **AC-36.2** `/swagger-ui.html` shows the page; "Try it out" on `POST /api/v1/accounts` creates an account (`201`).
- [ ] **AC-36.3** Each endpoint lists **every** answer it can give, with status, error code and one line: the same cases as NST-9's "response mapping" and NST-11.
- [ ] **AC-36.4** The error answers point to one `ErrorResponse` schema (the standard shape), not a copy per endpoint.
- [ ] **AC-36.5** The request fields show their rules (for example `code` max 100 characters, `type` one of `ASSET, LIABILITY, EQUITY, INCOME, EXPENSE`).
- [ ] **AC-36.6** The list of error codes with their meaning (the FRD §8.3 table) is visible in the docs, in one place.
- [ ] **AC-36.7** `./mvnw test` green; the app starts with no new warnings.

## 5. Proof (for the reviewer)

1. A screenshot or copy of the Swagger UI page.
2. The `201` from "Try it out".
3. The part of `/v3/api-docs` for `POST /api/v1/accounts`, copied into the PR.

## 6. Know this first

### 6.1 OpenAPI and Swagger

- **OpenAPI** is a standard format (JSON or YAML) that describes an HTTP API: endpoints, request bodies, answers, errors. It is the industry standard; banks with open APIs publish one.
- **Swagger UI** is a web page that reads that JSON and shows it nicely, with a "Try it out" button.
- **springdoc-openapi** is the library that builds the JSON **from your Spring code**: it reads `@RestController`, `@PostMapping`, your records and even `@NotBlank` and `@Size`.

```
your controllers + records  ──springdoc──►  /v3/api-docs (JSON)  ──►  Swagger UI page
                                                                  └──►  other teams' generated clients
```

### 6.2 What springdoc finds alone, and what you add

| springdoc finds alone | you add with annotations |
|---|---|
| URLs, methods, request record, `@NotBlank`, `@Size` | a short summary per endpoint |
| the success answer type | **every error answer**: springdoc cannot know what `GlobalExceptionHandler` returns |

The annotations come from `io.swagger.v3.oas.annotations`: `@Operation` (summary), `@ApiResponse` (one answer: status, description, schema).

### 6.3 Code first vs contract first

- **Code first** (this ticket): write the code, the docs are generated.
- **Contract first** (API-first): write the OpenAPI file first, generate the code from it.

Big teams with many callers often go contract first. Code first is a good, honest start. Know both words for interviews.

## 7. Hints

- Pick the springdoc version that supports **Spring Boot 4**. The springdoc site has a version table.
- Add the dependency, start the app, open the page **before** you add any annotation. See what you get for free.
- Too many `@ApiResponse` lines make the controller hard to read. Look for a way to group them (a custom annotation that holds several `@ApiResponse`).
- For AC-36.6: the API's top description (`@OpenAPIDefinition` or a small config bean) can hold the error code table.
- Swagger UI in production is a security question. Who may see it? Write one line about it in the PR.

## 8. Out of scope

- Contract-first generation.
- Contract tests between services (later, when `payment-service` exists).
- Publishing the docs outside the laptop.
- The shared error library → NST-38.
