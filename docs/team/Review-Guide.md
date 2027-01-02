# How we review each other

Goal: **both of us understand all the code.** Not to find faults.

## The reviewer: 3 steps

1. **Say it back.** 2 lines: what does this PR do?
2. **Ask one "why".** About a choice, not about style.
3. **Try to break it.** Change one input or break one line, run the tests.

## Check these 6 things

- The code does what the ticket and the FRD say.
- The code is simple: you read each method top to bottom in one go, without the debugger. Robust, not clever.
- Every rule has a test, and the test can really fail.
- Errors use the standard shape. No `500` for a bad input.
- Money is a whole number. A failure never leaves half-written data.
- Only this ticket is in the PR.

## Comment labels

- **question:** please explain
- **suggestion:** an idea, you decide
- **issue:** wrong or unsafe. **Blocks the merge.**
- **learning:** worth keeping (add to `Knowledge-Log.md`)

## Approve when

No open **issue**, tests green, 3 steps done.

## The author

- Fill the PR text. Write **"What I learned"** (1 to 3 lines).
- After a hard ticket, explain it to the other in 10 minutes.
