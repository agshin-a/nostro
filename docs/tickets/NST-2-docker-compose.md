# NST-2 · Postgres and the app in Docker Compose

- **Old ID:** LED-002
- **Epic:** E0 Foundation
- **Type:** Task
- **Status:** ✅ Done (2026-11-01)
- **Assignee:** Agshin
- **Depends on:** NST-1
- **FRD:** NFR-4 (own database)

## Story
As the developer, I want one command that starts Postgres and the app, so that I can run the service the same way every time.

## Done means
- `docker compose up` starts Postgres (with a health check) and `ledger-service`.
- The app waits until Postgres is healthy.
- Passwords come from `.env`, not from the compose file.
