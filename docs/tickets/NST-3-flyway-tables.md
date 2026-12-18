# NST-3 · Database tables with Flyway (V1–V4)

- **Old ID:** LED-003
- **Epic:** E0 Foundation
- **Type:** Task
- **Status:** ✅ Done (2026-11-01)
- **Assignee:** Agshin
- **Depends on:** NST-2
- **FRD:** §2.6, §2.9, NFR-4

## Story
As the developer, I want the four Phase 1 tables created by versioned migrations, so that the database is the same on every machine.

## Done means
- `V1` account, `V2` journal_entry, `V3` posting, `V4` idempotency_key.
- Flyway applies them at start-up. `flyway_schema_history` exists.
- Applied files are never edited. Changes go into a new `V` number.
