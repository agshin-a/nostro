# NST-1 · Project skeleton

- **Old ID:** LED-001
- **Epic:** E0 Foundation
- **Type:** Task
- **Status:** ✅ Done (2026-10-21)
- **Assignee:** Agshin
- **Depends on:** none
- **FRD:** §13 step 4

## Story
As the developer, I want an empty Spring Boot service that builds and starts, so that every later ticket has a place to live.

## Done means
- `ledger-service` has a pom (Spring Boot 4.1.1, Java 25) and the Maven wrapper.
- `./mvnw package` gives a jar that starts.
- `.gitignore` ignores `/target`.
