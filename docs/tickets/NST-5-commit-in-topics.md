# NST-5 · Commit the work so far, one topic per commit

- **Old ID:** LED-005
- **Epic:** E0 Foundation
- **Type:** Chore
- **Status:** ✅ Done (one commit `8d075bb` on `main`; the topic split was skipped)
- **Assignee:** Agshin
- **Priority:** High (small, and it gets harder later)
- **Depends on:** none

## Story
As the developer, I want my finished work in Git in small commits, so that history shows what changed and why.

## Scope
- In: pom and compose changes; controller, DTO and `ApiPaths`; the notes and tickets.
- Out: any new feature.

## Acceptance criteria
- [ ] At least 3 commits, one topic each, each message names the topic.
- [ ] `git status` is clean afterwards.
- [ ] `.env` is not committed.

## Notes for the developer
- Staged now: pom, compose, controller, DTO, `ApiPaths`. Check `.env` is in `.gitignore` before `git add`.
- Ask the mentor to review the messages before you commit.
