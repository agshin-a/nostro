# NST-46 · A transfer between two markets (saga in `payment-service`)

- **Old ID:** NOS-009
- **Epic:** E6 Markets (several countries)
- **Type:** Story
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-35, NST-43, NST-44, NST-40
- **FRD:** FR-12, Example 7, FRD §12 question 7

## Business requirement

A customer in one market pays a customer in another. Two ledgers are involved, so the payment service drives two steps and must undo the first if the second fails. This is a real banking problem, and it is why the project is called Nostro.

## Rules
- Steps: compliance check (NST-40), entry in the sender cell, then a call to the **receiver cell's `payment-service`**, which posts the entry there. Never a direct call to another cell's ledger (BR-12.7).
- **Undo only on a final "no"** (BR-12.8): reverse the sender entry (FR-4) only when the receiver refuses (for example `LDG3001`). A timeout or `5xx` is not a "no": retry with the **same** key, or look the entry up by reference, until the answer is final.
- Keys are derived from the transfer id: `trf-{id}-out`, `trf-{id}-in` (BR-12.9).
- Only account reference, amount, currency and transfer id cross the border (BR-12.10).
- The state of the transfer is stored (`STARTED`, `SENDER_POSTED`, `COMPLETED`, `COMPENSATED`) so a crash in the middle can be continued.
- One currency only (BR-12.12).

## Acceptance criteria
- [ ] Happy path: Example 7 end to end, both balances correct.
- [ ] The receiver refuses (`LDG3001`): the sender entry is reversed and A has the money again.
- [ ] The receiver times out but saved the entry: no reversal; the retry gets `200` and money exists once (AC-12.6).
- [ ] The service crashes after the sender entry: on restart it finishes or compensates, and money is never lost or paid twice.
- [ ] Sending the same transfer twice moves money once.

## For the developer
- Compare: the saga (undo by a new step) and a distributed transaction (two-phase commit). Why do banks avoid the second?
- Explain with Example 7 why undoing after a **timeout** can create money.
