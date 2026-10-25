# Ledger and money

## Money amounts *(2026-10-19)*

Store as a **`long` in minor units** (Postgres `BIGINT`): 30.00 PLN = 3000 grosze. Payment companies do this; core banking often uses `BigDecimal`/`NUMERIC`. Pattern: **store whole minor units, calculate (interest, FX) with `BigDecimal`, round once.**

## Normal side (debit/credit) *(2026-10-19)*

Not stored. It is derived from the account type (FRD BR-1.2); storing both would let them disagree.

## No balance copy in `account-service` *(2026-10-19)*

```
ledger-service  [balance]  <- single source of truth
account-service [balance copy]  X  two copies drift apart
```

No shared transaction between two services: one write can succeed while the other fails. On salary day the copies show different balances and nobody knows which is right. Full answer: FRD §1.4.

## Account table so far *(2026-10-19)*

`id` (UUID), `code`, `type` (enum), `currency` (3 letters), `allow_negative` (boolean), `balance` (`long`, minor units), audit `created_at/by`, `updated_at/by` (track changes to the account definition, not balance). Full change history = a separate audit log table, later.

## Why an `id` besides the code, and why a UUID *(2026-10-21)*

```
entry_line.account_id --> account.id (UUID)      code is just a column
```

Entry lines are immutable, so they must not point to the code: renaming `PLN-CUST-000123` would mean updating 2,000,000 lines. With `account_id`, a rename is one update on one row.

UUID over a sequence: can't be guessed or counted (`/accounts/8`, `/accounts/9` reveal how many accounts exist), and two systems can create ids with no shared counter. Price: 16 bytes instead of 8, harder to read in logs, scattered index (UUID v7 reduces this).
