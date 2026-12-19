# NST-7 · `traceId` on every answer

- **Old ID:** LED-007
- **Epic:** E1 Accounts (cross-cutting)
- **Type:** Story
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Depends on:** NST-6
- **FRD:** §8.2, §8.3, NFR-8

## Story
As support staff, I want every request to carry one ID that appears in the answer and in the logs, so that I can follow one payment through all services.

## Scope
- In: read `traceId` from the request header if present, else make one; put it in the response (header and error body); put it in every log line of that request.
- Out: tracing across services with a tool (later, with Actuator and observability).

## Acceptance criteria
- [ ] Request without the header: answer has a new `traceId`.
- [ ] Request with the header: answer has the same value.
- [ ] The same value is in the log lines of that request.
- [ ] Logs never contain customer personal data (NFR-8).

## Notes for the developer
- Open design question for you: where does a "for every request" step belong, and why is it not in the controller?
