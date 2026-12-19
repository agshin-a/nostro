# NST-28 · Fix: the right violation wins, and `currency` has a clear message

- **Old ID:** LED-028
- **Epic:** E1 Accounts (FR-1)
- **Type:** Task (bug fix)
- **Status:** ⬜ To do
- **Assignee:** Ramin
- **Reviewer:** Agshin
- **Depends on:** NST-26 (its red tests show the bugs)
- **FRD:** §8.3 (the violation list and its messages)
- **Part of:** NST-24 (split)

## Business requirement

The caller reads the error to decide what to fix. If the error names the wrong problem, or shows an internal library text, the caller cannot act on it. One field gets **one** item, and the item shows the most basic problem first: a missing value is `REQUIRED`, before any "wrong value".

Two cases do not follow this today.

## The bugs

**Bug 1: the wrong violation wins.** The handler picks the best item with the list `REQUIRED`, `TOO_LONG`, `INVALID_FORMAT`. A violation that is not in the list (`NOT_ONE_OF`, `UNKNOWN_VALUE`, `INVALID_COMBINATION`) gets the position `-1`, so it **beats** the listed ones.

Request: `{ "code": "CUST:1:AVAILABLE", "type": "", "currency": "PLN" }`

| | `type` item |
|---|---|
| Today | `NOT_ONE_OF` |
| Expected | `REQUIRED` |

**Bug 2: a library text leaks.** `currency` has `@Size(min = 3, max = 3)` with no message key. The answer shows the library's own key as the `violation`.

Request: `{ "code": "CUST:1:AVAILABLE", "type": "LIABILITY", "currency": "US" }`

| | Answer |
|---|---|
| Today | `violation`: `jakarta.validation.constraints.Size.message` |
| Expected | `400 LDG1001`, one item `body:currency`, `UNKNOWN_VALUE` (a two-letter currency is not real, like `XYZ`) |

**Related case:** a **blank** currency (`""`) is a missing value, not an unknown one. Expected: `400 NOS1000`, one item `body:currency`, `REQUIRED`. Today the handler may answer `LDG1001`, because a failed `@ValidCurrency` anywhere switches the code.

## Rules
- Order of violations on one field: `REQUIRED`, then `TOO_LONG`, then `INVALID_FORMAT`, then all others.
- The error `code` is `LDG1001` only when the **shown** item for `currency` is `UNKNOWN_VALUE`. Otherwise `NOS1000`.
- Every `violation` in an answer is a word from the FRD list. A raw library key must never appear.

## Acceptance criteria
- [ ] Type `""` gives one item `REQUIRED` (bug 1).
- [ ] Currency `US` gives `400 LDG1001`, one item `UNKNOWN_VALUE` (bug 2).
- [ ] Currency `""` gives `400 NOS1000`, one item `REQUIRED`.
- [ ] The three tests were written **first** (in NST-26), seen red, then green after the fix.
- [ ] No other test of NST-26 or NST-27 turned red.

## For the developer
- Chosen way for bug 2: remove `@Size` from `currency`. `@ValidCurrency` already refuses `US`. Check with the mentor if you see a reason to keep it.
- One position for unlisted violations is easier than several `-1`. Think about what number they should get.
- If you read the FRD differently on the blank currency, say so **before** coding. The FRD changes first.
