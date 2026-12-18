# Nostro — Tech Stack and Versions

> Reference notes, not tasks. Update this file whenever a version decision changes.
> **Last checked:** 2026-09-27

## Core versions

| Component | Version | Status | Supported until |
|---|---|---|---|
| **Java** | **25 LTS** (Temurin), latest patch 25.0.4 | LTS, released 2025-09-16 | Several years (LTS) |
| **Spring Boot** | **4.1.x**, latest 4.1.1 | Current release line | 2027-07-31 |
| **Maven** | **3.9.x**, latest 3.9.16, used through the Maven Wrapper (`mvnw`) | Stable | Current stable line |

## Why these versions

### Java 25 LTS
- It's the newest **LTS** (long-term support) release. Java 26 and 27 are short-lived non-LTS releases that get about 6 months of updates each.
- The next LTS is **Java 29** (expected September 2027).
- **Rule:** a banking system is always built on an LTS release. You want security patches for years, not months.
- **Distribution:** Eclipse Temurin (free, TCK-certified). Install and switch versions with SDKMAN.

### Spring Boot 4.1.x
- The newest release line. It's built on Spring Framework 7 and Jakarta EE 11.
- It supports **Java 17–26**, so Java 25 is fully covered.
- **Don't use Spring Boot 4.0** for new work: it reaches end of life on 2026-12-31.
- **Don't use Spring Boot 3.5:** it reached end of life on 2026-06-30.
- Spring Boot releases a new minor version about every 6 months (May and November), and each one gets about 1 year of open-source support. Plan one minor upgrade a year. The next is 4.2 (expected November 2026).
- Companion libraries, such as Spring Modulith, have to match the Boot generation. Let the Spring Boot BOM manage their versions; don't pin them yourself.

### Maven 3.9.x (through the wrapper)
- **Maven 4 is still a release candidate** (4.0.0-rc-7, released 2026-09-24). Never build a production project on a release candidate.
- **The Maven Wrapper** (`mvnw`, `.mvn/wrapper/`) pins the exact Maven version in the repository. Your laptop, a teammate's laptop and GitLab CI then all build with the same Maven. Commit the wrapper files to Git.
- Revisit this once Maven 4 reaches GA and Spring Boot officially supports it.

## Project structure (planned)

> Agreed on 2026-10-10. Folder names are a suggestion; choosing them is part of T11 and T21.

"Module" means two things in this project.

**1. Modules inside the core application.** Top-level packages in one Spring Boot app; Spring Modulith enforces the boundaries. Each owns its own database schema.

| When | Modules |
|---|---|
| T21 (skeleton) | `customer`, `accounts`, `ledger`, `payments`, `history`, `shared` |
| T33 (Kafka) | `notifications` |
| After T48 (optional) | `cards`, `deposits`, `loans`, `insights`, `search`. **Cards: newer proposal (2026-12-18)** as its own `card-service`, after the FR-8 holds; see `docs/discussions/2026-12-18-cards-and-card-processors.md` |

**2. Separate applications, all in the one `nostro` repository.**

| When | Application | Why separate |
|---|---|---|
| T21 | Core app (holds the modules above) | — |
| T35 | `rail-simulator` (fake sponsor bank) | Plays an external party; shares no code with the core |
| T36–T37 | Payments worker (Temporal) | Long-running workflows that depend on external networks |
| Later | Ledger, extracted from the core | The blueprint's target (§4.2) |

**How the repository grows:**

| Folder or file | Arrives with |
|---|---|
| `docs/` | Now (local only, not in Git) |
| `playground/` | D01 |
| `README.md`, `LEARNINGS.md`, `.editorconfig` | T11 |
| `docker-compose.yml`, `Makefile` | T20 |
| `core/` | T21 |
| `rail-simulator/` | T35 |
| `payments-worker/` | T36–T37 |

**Two rules:**

- **The ledger starts as a module.** T25 builds it inside the core app; it becomes a separate service later. Split when there's a reason.
- **Start with one Maven project.** It becomes a multi-module build when the second application arrives at T35.

## How to check versions yourself

Do this before starting any new service or module:

| Question | Where to look |
|---|---|
| Is this version still supported? When does support end? | endoflife.date (for example `endoflife.date/spring-boot`, `endoflife.date/oracle-jdk`) |
| Which Java and Maven versions does this Spring Boot version support? | Spring Boot reference documentation → "System Requirements" |
| What does a correctly generated project look like? | start.spring.io |
| What's the latest stable Maven, and is 4.x GA yet? | maven.apache.org → Release History |
| Which JDK builds can I install? | `sdk list java` (SDKMAN) |

## Upgrade policy (proposal; confirm it in an ADR later)
- **Java:** stay on the current LTS. Move to the next LTS within about 6 months of its release, once Spring Boot supports it.
- **Spring Boot:** apply patch releases (4.1.x) as soon as they're out, because they carry security fixes. Upgrade the minor version (4.1 → 4.2) once a year, before the current line's support ends.
- **Dependencies:** let the Spring Boot BOM manage versions. Only override a version when there's a CVE fix you can't wait for, and add a comment explaining why.
