# NST-6 · One standard error answer

- **Old ID:** LED-006
- **Epic:** E1 Accounts (cross-cutting, used by every endpoint)
- **Type:** Story
- **Status:** ✅ Done (merged 2026-11-07, PR #1)
- **Assignee:** Agshin
- **Priority:** High (blocks NST-8 and everything after)
- **Depends on:** NST-4
- **FRD:** §8.3 (error shape and codes), §8.2

## Story
As a caller of the ledger, I want every error in the same shape with a stable code, so that my code can react to `code` and never has to read the text.

## Why
Today the `400` is Spring's default. Other services cannot depend on it. If each endpoint made its own error, callers would need a different parser for each one.

## Scope
- In: the error shape (`traceId`, `timestamp`, `error` with `status`, `code`, `category`, `message`, `details[]`); the `ErrorCode` list with status and category; one place that turns exceptions into this shape; the body-check failure becomes `NOS1000` (VALIDATION_FAILED) with `details`.
- Out: the other common request errors (NST-23); the traceId value itself (NST-7); business errors that do not exist yet (add each code in the ticket that needs it).
- Agreed 2026-11-07: this ticket is a thin foundation. The main feature (NST-9) comes next. The extra handlers moved to NST-23.

## Acceptance criteria
- [x] `POST /accounts` with `{}` gives `400`, code `NOS1000` (VALIDATION_FAILED), category `VALIDATION`, and one `details` item per bad field.
- [x] The text may change later; the `code` may not.
- Moved to NST-23: broken JSON, unknown URL, unsupported method.

## Notes for the developer
- Look for a class-level advice for controllers. Think about why one place is better than a try/catch in each method.
- Ask yourself: which exception does a failed `@Valid` throw? Find it in the log of a failing request.
- Production tip: never put a stack trace or SQL in `message`.
