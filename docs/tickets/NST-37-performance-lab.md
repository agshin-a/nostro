# NST-37 · Performance lab: realistic data and query proof

- **Old ID:** LED-037
- **Epic:** E4 Safety (cross-cutting, used by every query ticket)
- **Type:** Task
- **Status:** ⬜ To do
- **Assignee:** Agshin
- **Reviewer:** Ramin
- **Depends on:** none (works on V1–V4 today; later tickets extend it)
- **FRD:** §9.2 (NFR-13, NFR-14), §9.2.4

## 1. Business requirement

At full size one market has over a billion postings a year (FRD §9.2.1). A query that is fast with 100 rows can take seconds with that much data, and customers then wait for their balance and history.

We cannot test with a billion rows on a laptop. But we can test with enough rows that a missing index **hurts**. This ticket builds that lab once. Every later ticket that adds a query uses it to prove its speed (FRD §9.2.4).

## 2. What the lab is

1. **A seed script** that fills the local database with lab data.
2. **`pg_stat_statements`** switched on in Docker Compose, so we can see which queries take the most time.
3. **A load tool** (`k6`) that sends many users at once and reports p95.
4. **A short guide** in `docs/` on how to read a query plan, with the first real example.

## 2a. The drills that use this lab

| Drill | Ticket | Who |
|---|---|---|
| 1. The foreign-key trap | NST-20 | Ramin |
| 2. Salary-day outage | NST-19 | Agshin |
| 3. Payments queue behind one row | NST-16 | Ramin |
| 4. The night job hurts the day | FR-9 ticket, Phase 2 | Agshin |

Each drill: build the incident, watch it fail, investigate, fix, prove, postmortem.

## 3. The lab data

| What | Amount | Why |
|---|---|---|
| Accounts | 1,000,000 | Customer accounts plus a few bank accounts |
| Entries | about 3,300,000 | Balanced, 2 or 3 postings each, like examples 1 and 2 |
| Postings | about 10,000,000 | Enough that a full read is clearly slow |
| One bank account with many postings | 1,000,000 postings on `BANK:INCOME:FEES:PLN` | The worst case for the statement (NST-19) |

Rules for the data:
- **Books must balance:** every entry has debits = credits, and every stored balance = the sum of its postings. Lab data that breaks the ledger's rules gives wrong lessons.
- The script runs in a few minutes and can be run again on an empty database.
- It lives in the repo (for example `ledger-service/perf/`), not on one laptop.
- When a later ticket adds columns (NST-30), that ticket updates the script.

## 4. What you will see

```
EXPLAIN ANALYZE SELECT ... FROM account WHERE code = 'CUST:500000:AVAILABLE';

Index Scan using account_code_key on account  (actual time=0.03..0.04 rows=1)
Execution Time: 0.06 ms
```

```
EXPLAIN ANALYZE SELECT ... FROM account WHERE created_by = 'system' AND currency = 'EUR';

Seq Scan on account  (actual time=0.01..180.4 rows=12000)
  Filter: ...   Rows Removed by Filter: 988000
Execution Time: 181.2 ms
```

The first one jumps to 1 row with the index. The second one reads all 1,000,000 rows and throws away 988,000. That difference is what this lab makes visible.

## 5. Acceptance criteria

- [ ] **AC-37.1** One command fills an empty local database with the lab data in section 3.
- [ ] **AC-37.2** After the seed: for each currency, total debits = total credits, and every stored balance = the sum of its postings (one SQL check each, in the guide).
- [ ] **AC-37.3** `pg_stat_statements` is on in Docker Compose. The guide shows how to list the 10 queries with the most total time.
- [ ] **AC-37.4** The guide shows the plan of `findByCode` on the lab data (index scan, time) and of one query without an index (seq scan, time), side by side, with 3 lines saying what the difference means.
- [ ] **AC-37.5** `findByCode` meets NFR-13 on the lab data (p95 ≤ 50 ms for a get).
- [ ] **AC-37.6** A load tool (`k6`) runs from Docker with one command. A first script sends 50 users to `GET /accounts/{code}` with random lab accounts for one minute and prints the p95. This is the **baseline**; the drills in NST-19, NST-20 and NST-16 reuse the tool.
- [ ] **AC-37.7** `docs/postmortems/` exists, with a short README that says: one file per drill or real incident, named `YYYY-MM-DD-short-name.md`.

## 6. Know this first

### 6.1 What an index is

A table is like a pile of papers in the order they arrived. To find one, you read them all: a **Seq Scan**. An **index** is a sorted list of one or more columns, with a pointer to each row. To find one, you jump to it: an **Index Scan**.

`account.code` already has one, because `UNIQUE` creates an index (V1).

### 6.2 How to read a plan

`EXPLAIN ANALYZE` runs the query and tells you **how** it found the rows and **how long** each step took.

| Words in the plan | Meaning |
|---|---|
| `Seq Scan` | Read the whole table. Fine for small tables, a problem on `posting`. |
| `Index Scan` | Jump with the index, then read the rows. |
| `Index Only Scan` | Everything needed was in the index; the table was not touched. The best case. |
| `Rows Removed by Filter` | Rows read and thrown away. A big number means a missing index. |
| `actual time` | Real milliseconds. |

### 6.3 Why data must be realistic

PostgreSQL chooses the plan from statistics about the data. With 100 rows, it often picks `Seq Scan` even when an index exists, because reading 100 rows is faster than using the index. So a plan on a tiny table tells you nothing about production.

## 7. Hints

- PostgreSQL can make many rows in one statement with `generate_series(1, 1000000)`. That is much faster than inserting row by row from Java.
- Make the entries first, then the postings from the entries, then set each account's balance from its postings. Then the books balance by construction.
- Run `ANALYZE` after the seed, so PostgreSQL's statistics are fresh.
- `pg_stat_statements` needs a setting in the Postgres container (`shared_preload_libraries`) and `CREATE EXTENSION`.
- Name the columns in `findByCode` instead of `SELECT *`. Read in the guide why it matters (hint: `Index Only Scan`, and what happens when a column is added).

## 8. Out of scope

- The drills themselves → NST-19, NST-20, NST-16 (see 2a).
- A read replica, partitions, the key clean-up job → Phase 2 and 3 (FRD §9.2.6).
- Year-3 size (a billion rows).
