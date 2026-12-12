# LED-023 · Common request errors in the standard shape

- **Epic:** E1 Accounts (cross-cutting, used by every endpoint)
- **Type:** Task
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** LED-006
- **FRD:** §8.3

## Story
As a caller of the ledger, I want a broken request, a wrong method or an unknown URL to come back in the same error shape, so that I never have to parse Spring's default answer.

## Why
After LED-006 only the failed body check (`NOS1000`) uses the standard shape. The other common request problems still return Spring's default answer. This was split off on 2026-11-07 so that the main feature (LED-009) is not blocked.

## Rules
- The `NOS` codes are used by every service, with the same number (mentor context §4, 2026-11-05).

## Acceptance criteria
- [ ] A broken JSON body gives `400 NOS1001` (MALFORMED_REQUEST), category `VALIDATION`. Exception: `HttpMessageNotReadableException`.
- [ ] A wrong HTTP method, for example `GET /accounts`, gives `405 NOS1002` (METHOD_NOT_ALLOWED). Exception: `HttpRequestMethodNotSupportedException`.
- [ ] A body that is not JSON gives `415 NOS1003` (UNSUPPORTED_MEDIA_TYPE). Exception: `HttpMediaTypeNotSupportedException`.
- [ ] An unknown URL gives `404 NOS3001` (ENDPOINT_NOT_FOUND). Exception: `NoResourceFoundException`.
- [ ] Any other exception gives `500 NOS4001` (INTERNAL_ERROR). No stack trace and no SQL in `message`.

## Notes for the developer
- Same shape as the `NOS1000` handler, without the `details` list. After the second handler, think about one small private method that builds the `ResponseEntity` from the code, the message and the details.
- A `405` should also send an `Allow` header. Is it in the FRD? If not, decide whether to add it.
- The catch-all `Exception` handler must not hide the more specific ones. Why does Spring pick the specific one?
