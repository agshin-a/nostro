# NST-43 · Two market cells on your computer (data residency)

- **Old ID:** NOS-006
- **Epic:** E6 Markets (several countries)
- **Type:** Task
- **Status:** ⬜ To do (after Phase 1, NST-21)
- **Assignee:** to be decided when E6 starts
- **Depends on:** NST-33, NST-40
- **FRD:** FR-12 (BR-12.1, BR-12.2, AC-12.2), NFR-9

## Business requirement

A regulator can say: the data of our customers must stay in our country. We prove it the practical way: two cells, each with its own services and its own database, and no route between the databases.

## Rules
- Docker Compose with two projects (`market-pl`, `market-de`): each has `ledger-service` (and later the other services), its own PostgreSQL, its own network.
- The same image, started with Spring profile `pl` or `de` (NST-33).
- The ledger of one cell cannot reach the database of the other (separate networks, separate credentials).
- Backups of each cell stay in that cell's volume.

## Acceptance criteria
- [ ] Both cells start from the same build, with different profiles.
- [ ] AC-12.2 from the container of cell DE, a connection to the PL database fails.
- [ ] An account created in PL does not exist in DE.
- [ ] `docker compose ps` for each project shows its own database.

## For the developer
- This is the real use case for **sharding by region**, not by hash. Write in your own words why a hash does not help here.
- Think about the cost: every cell is one more thing to run and to update.
