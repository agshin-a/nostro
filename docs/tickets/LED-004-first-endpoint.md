# LED-004 · First endpoint: `POST /api/v1/accounts` accepts a body

- **Epic:** E1 Accounts (FR-1)
- **Type:** Task
- **Status:** ✅ Done (2026-11-02)
- **Assignee:** Agshin
- **Depends on:** LED-003
- **FRD:** §8.1, §8.4.1

## Story
As the developer, I want the first URL to answer, so that I can see the whole path from request to code.

## Done means
- `LedgerAccountController`, `CreateAccountRequest` (record), `ApiPaths`.
- Empty `{}` gives a `400`. A body with `code`, `type`, `currency` gives `201`.
- It saves nothing yet. Saving is LED-009.
