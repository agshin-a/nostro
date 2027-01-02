# Nostro — Knowledge Notes

> My questions during the project, with the answers we agreed on. Claude adds a new entry whenever I ask something and we settle the answer.
> **Not here:** tasks (→ `Nostro-Learning-Tasks.md`), decisions (→ mentor context §4), single English words (→ `Words.md`), versions (→ `Nostro-Tech-Stack.md`).
> **Open quick-check questions are not answered here**; they move in only after I've answered them and Claude has reviewed my answer.

## Contents

- [Build and Maven](#build-and-maven)
- [Spring Boot project setup](#spring-boot-project-setup)
- [Money and the ledger](#money-and-the-ledger)
- [Resilience](#resilience)
- [Docker and Compose](#docker-and-compose)
- [Spring Boot and the database](#spring-boot-and-the-database)
- [REST API](#rest-api)

---

## Build and Maven

### What is a build, and why do we need it? *(2026-10-20)*

A **build** is the automatic process that turns source code (`.java` files, plain text) into one file you can run and ship, called an **artifact**. For us that's a `.jar`.

Why:
- **Same result everywhere:** my Mac, the CI runner and the server all build the same jar from the same `pom.xml`.
- **Tests act as a gate:** if a test fails, the build fails and no new jar is made.
- **One file to deploy:** later, Docker just copies the jar and runs it.

Kitchen picture: `.java` files = raw ingredients, phases = recipe steps, plugins = appliances, tests = tasting before serving, the jar = the meal on the plate.

### What is a plugin? *(2026-10-20)*

An add-on tool that gives a program a new skill; the program itself doesn't change. **Maven alone only knows the order of the steps. Every real job is done by a plugin:**

| Plugin | Job |
|---|---|
| Compiler | `.java` → `.class` |
| Surefire | runs the tests |
| Jar | makes the thin jar |
| `spring-boot-maven-plugin` | repackages it into the runnable fat jar |

### Lifecycle, phases and goals *(2026-10-20)*

- **Phases** are the fixed steps, in order: `validate → compile → test → package → verify → install`.
- Asking for one phase also runs **all phases before it**: `./mvnw package` = validate + compile + test + package.
- A phase does nothing by itself. **Goals** (one job of a plugin, written `plugin:goal`, e.g. `compiler:compile`) are **bound** (attached) to phases and do the work.
- `<packaging>jar</packaging>` binds the defaults: `compiler:compile` → compile, `surefire:test` → test, `jar:jar` → package.
- Listing a plugin in the pom is **not enough**. It also needs to know which goal to run (`<executions>`), unless a parent pom already declares it.
- Two goals in the same phase: the packaging's goals run first, then the ones from the pom.

Source: Maven guide "Introduction to the Build Lifecycle".

### Thin jar vs fat jar *(2026-10-20)*

| | Thin jar | Fat jar |
|---|---|---|
| Made by | `jar:jar` | `spring-boot:repackage` (runs right after `jar:jar` in `package`) |
| Contains | only my classes | my classes + every dependency jar in `BOOT-INF/lib/` + a launcher |
| Size (empty project) | about 5 KB | about 20 MB |
| `java -jar` | fails: Spring isn't inside | runs on any machine with Java 25 |

With `spring-boot-starter-parent`, the plugin needs **no** `<executions>`: the parent already binds `repackage`. Check it with `./mvnw help:effective-pom` and search for `repackage`.

Source: Spring Boot docs → Build Tool Plugins → Maven → "Packaging Executable Archives".

### Which plugins does `ledger-service` use now? *(2026-10-20)*

**Only one written in the pom: `spring-boot-maven-plugin`.** The basic ones (resources, compiler, surefire, jar, install) are already bound by `<packaging>jar</packaging>`, and `spring-boot-starter-parent` sets their versions and config (for example, compiling for Java 25 from `<java.version>`). Writing them out again only adds noise.

Added later, each when a task needs it (rule 6):

| Plugin | Why | When |
|---|---|---|
| Failsafe | runs slow integration tests (`*IT`) apart from unit tests | T14, Testcontainers |
| JaCoCo | test coverage report | D06, testing pyramid |
| Jib or `spring-boot:build-image` | builds a Docker image without a Dockerfile | D09, Docker |

### What is a classpath? *(2026-10-20)*

The **list of places (folders and jars) where Java looks for classes**. When code says `new SpringApplication(...)`, the compiler (at build time) or the JVM (at run time) walks this list, in order, until it finds `org/springframework/boot/SpringApplication.class`. Not found → compile error `cannot find symbol`, or at run time `ClassNotFoundException` / `NoClassDefFoundError`.

Maven builds **three classpaths**, and scope decides who's on which:

| Classpath | Used by | Contains |
|---|---|---|
| compile | compiler for `src/main` | `target/classes` + `compile` and `provided` jars |
| test | compiler + Surefire for `src/test` | the above + `target/test-classes` + `runtime` and `test` jars |
| runtime | the running app | `target/classes` + `compile` and `runtime` jars |

The fat jar **is** the runtime classpath packed in one file: `BOOT-INF/classes/` (my code) + `BOOT-INF/lib/*.jar` (the libraries). The jars themselves live in `~/.m2/repository/` on my Mac.

See it: `./mvnw dependency:build-classpath` prints the list.

### What are "runtime jars"? *(2026-10-20)*

Libraries with `<scope>runtime</scope>`: **needed when the app runs, never when my code compiles**. They fit the "code against an interface, plug in the implementation later" idea:

- My code uses only `java.sql.Connection`, `DataSource` (interfaces, part of the JDK).
- The Postgres driver (`org.postgresql:postgresql`) is the **implementation**, found at run time.
- `runtime` scope keeps the driver **off the compile classpath**, so nobody can write `import org.postgresql...` in `src/main` by mistake. Switching to another database = change one dependency, not the code.

Other typical runtime jars: a Logback/Log4j2 backend behind the SLF4J API, Flyway's database-specific module.

### What is a dependency scope? *(2026-10-20)*

The **scope** says *when* a library is available: while compiling `src/main`, while running tests, at runtime, and whether it goes **inside the fat jar**.

| Scope | Compile `src/main` | Tests | Runtime / in fat jar | Nostro example |
|---|---|---|---|---|
| `compile` (default) | ✅ | ✅ | ✅ | `spring-boot-starter` |
| `test` | ❌ | ✅ | ❌ | `spring-boot-starter-test` (JUnit, AssertJ, Mockito) |
| `runtime` | ❌ | ✅ | ✅ | the Postgres JDBC driver (code talks to JDBC, never to the driver class) |
| `provided` | ✅ | ✅ | ❌ (someone else provides it) | the Servlet API on an external Tomcat; rare with Spring Boot |
| `system` | ✅ | ✅ | ✅ | none: a jar from a fixed path on disk, not downloaded. Deprecated; breaks on every other machine |
| `import` | only in `<dependencyManagement>`, type `pom`: copies a BOM's version list | | | not needed: the parent already does it |

Scope has **two jobs**: (1) which classpaths get the library, (2) whether it's **passed on** to whoever depends on my project (transitivity).

**What scope a transitive library ends up with.** Row = how *I* declared A; column = how A's pom declares its own dependency B:

| I declare A as ↓ / A declares B as → | compile | provided | runtime | test |
|---|---|---|---|---|
| **compile** | compile | — | runtime | — |
| **provided** | provided | — | provided | — |
| **runtime** | runtime | — | runtime | — |
| **test** | test | — | test | — |

Read it as: B gets the **narrower** of the two, and A's own `provided`/`test` dependencies are **never passed on** ("—" = left out). Nostro example: `spring-boot-starter-test` is `test` in my pom; inside it, JUnit is `compile` → JUnit becomes `test` for me, so it never reaches the production jar.

Rule of thumb: pick the **narrowest** scope that works. Test libraries in `compile` scope add megabytes to the production jar and let main code use test-only classes by mistake.

Source: Maven guide "Introduction to the Dependency Mechanism" → Dependency Scope.

### Transitive dependencies *(2026-10-20)*

**Transitive** = "the dependencies of my dependencies". I write 1 line (`spring-boot-starter`); Maven reads its pom, then the poms of what *it* needs, and so on with no level limit, and brings about 15 libraries (Spring core, autoconfigure, Logback, SnakeYAML, ...). See the whole tree with `./mvnw dependency:tree`.

Five tools keep that tree under control:

| Tool | Who uses it | What it does |
|---|---|---|
| **Mediation** | Maven, automatically | Two versions of one library in the tree → the **nearest** to my project wins; at equal depth, the **first declared** wins. |
| **Dependency management** | my pom / my parent | Fixes versions centrally, also for transitive ones. `spring-boot-starter-parent` does this for ~hundreds of libraries: that's why my starters need no `<version>`. |
| **Scope** | my pom | A `test` dependency (and everything below it) never reaches the production jar. |
| **Exclusion** | me (the user of a library) | "Bring Y, but **not** its Z." E.g. exclude the default Logback to use Log4j2. |
| **Optional** | the library author | "My Z isn't passed on; add it yourself if you need it." = excluded by default. |

**Good practice:** if my code `import`s a class directly, declare its library in my pom, even if it already arrives transitively. Otherwise an upgrade of the middle library that drops it breaks my build, and the pom no longer documents what I really use.

Source: Maven guide "Introduction to the Dependency Mechanism" → Transitive Dependencies.

### What is `<dependencyManagement>`? *(2026-10-20)*

A **price list, not a shopping cart**. It sets the version (and optionally scope/exclusions) of a library **for when it's used**, but adds nothing to the project by itself.

| Section | Adds the library? | Sets its version? |
|---|---|---|
| `<dependencies>` | ✅ yes | only if I write `<version>` |
| `<dependencyManagement>` | ❌ no | ✅ yes, for direct and transitive uses |

Where Nostro gets it: `ledger-service` → parent `spring-boot-starter-parent` 4.1.1 → its parent `spring-boot-dependencies` 4.1.1. That last pom is a **BOM** (bill of materials): about 650 `<dependency>` entries inside `<dependencyManagement>`, e.g. `postgresql` → `${postgresql.version}` = 42.7.13. So when I later add the Postgres driver without a version, I get 42.7.13, tested together with Spring Boot 4.1.1.

Override one version (only with a reason, e.g. a security fix): set the property, `<postgresql.version>…</postgresql.version>`, in my `<properties>`.

Without the parent, the same list comes in with `<scope>import</scope>` + `<type>pom</type>` inside my own `<dependencyManagement>`.

**Do I need my own `<dependencyManagement>`?** Not now: the parent's list covers everything `ledger-service` uses. The parent's section **is** the mechanism that fills in my missing versions. I add my own only when:

1. **A library family isn't in Spring Boot's list** but ships its own BOM: e.g. Spring Modulith (`spring-modulith-bom`) or Spring Cloud. Import that BOM with `scope import`, so its modules stay on one version.
2. **I must force a transitive version**, e.g. a CVE fix in a library I don't declare myself.
3. **I have several modules of my own** and want one place for their shared versions.

A single library outside the list (e.g. ArchUnit) just gets a `<version>` in `<dependencies>`, as a property.

**Why a BOM, by example** (quick check, answered by Claude 2026-10-20): Spring Modulith core, JPA, events and test written by hand at 2.0.1; later 3 bumped to 2.1.0, core forgotten. The modules call each other's internal code, so 2.1.0 events calls a method that 2.0.1 core doesn't have → **build green** (my code uses only the public API), but **`NoSuchMethodError` / `NoClassDefFoundError` at startup** or at the first event, with a stack trace deep in library code. With the BOM imported once, the 4 modules have no `<version>` → nothing to forget. Rule: a green build + `NoSuchMethodError` at runtime almost always means mixed versions → check `mvn dependency:tree`.

---

## Spring Boot project setup

### What makes a Maven project a Spring Boot project? *(2026-10-20)*

IntelliJ's plain Java/Maven wizard gives an empty pom and a "Hello and welcome!" `main`. That isn't Spring Boot. A Spring Boot project needs:

1. **Parent** `spring-boot-starter-parent`: manages the versions of all Spring libraries, so dependencies need no `<version>`.
2. **Core starter** `spring-boot-starter`.
3. **Test starter** `spring-boot-starter-test`.
4. **Build plugin** `spring-boot-maven-plugin`: builds the fat jar.
5. The **Maven wrapper** (`mvnw` + `.mvn/wrapper/`).
6. A main class with `@SpringBootApplication`, in the right package (`com.nostro.ledger`).

Easiest way: generate it on start.spring.io, then compare its pom with a plain one to see these pieces.

### When must `target/` be in `.gitignore`? *(2026-10-20)*

Before the **first build**, not before the folder exists. The first `./mvnw` run creates `target/` full of `.class` files and jars, which must never be committed.

---

## Money and the ledger

### How do we store money amounts? *(2026-10-19)*

As a **`long` in minor units** (Postgres `BIGINT`): 30.00 PLN is stored as 3000 grosze. Payment companies do this; core banking often uses `BigDecimal`/`NUMERIC`. The common pattern: **store whole minor units, calculate (interest, FX) with `BigDecimal`, round once.**

### Do we store an account's normal side (debit/credit)? *(2026-10-19)*

No. It's **derived from the account type** (FRD BR-1.2). Storing it too would let the two disagree.

### Why doesn't `account-service` keep its own copy of the balance? *(2026-10-19)*

Two copies drift apart: there's no shared transaction between two services, so one write can succeed while the other fails. On salary day, with thousands of postings, the copies end up showing different balances, and nobody knows which one is right. The ledger is the single source of truth. (Full answer: FRD §1.4.)

### Account table so far *(2026-10-19)*

code, type (enum), currency (3 letters), allow negative (boolean), balance (`long`, minor units), plus an internal `id` (see next note). Still open: audit fields (NFR-5).

### Why an `id` besides the account code, and why a UUID? *(2026-10-21)*

Entry lines are immutable, so they must not point to the account by its code: renaming `PLN-CUST-000123` would mean updating 2,000,000 lines. They store `account_id` instead, and the code is an ordinary column, so a rename is one update on one row.

UUID over a sequential number: it can't be guessed or counted (`/accounts/8`, `/accounts/9` reveal how many accounts exist and how fast the bank grows), and two systems can create ids without a shared counter and never collide. Price: 16 bytes instead of 8, harder to read in logs, and random UUIDs scatter across the index (time-ordered UUID v7 reduces this).

---

### Reversal: how a mistake is corrected *(2026-10-30)*

A saved entry is never changed or deleted (the books and a sent statement would disagree with no trace). A mistake is corrected by a **new** entry with the same lines and D/C swapped. Example: #41 deposit 50.00 to the wrong customer (D Settlement, C Agshin); #42 `REVERSAL` (D Agshin, C Settlement) brings the balance back from 70.00 to 20.00. Both stay. Source: FRD §2.11, FR-4.

### Where the reversal link lives *(2026-10-30)*

On `journal_entry`, not `posting` (a reversal corrects the whole entry; flipping one line would unbalance it) and not `account` (an account has many entries). Fields: `UUID reversedEntryId` (null for normal entries) and `String reason`. Only the reversal stores the link; "reversed by #42" on the original is found by searching `reversedEntryId = 41`, because the original row can't be changed. Rules like "a reversal needs a reason" are service checks, later also a `CHECK` constraint.

### Effective date vs created at *(2026-10-30)*

`effectiveDate` (`LocalDate`, DB `DATE`) = the business day the entry belongs to; the caller can choose it, not in the future (BR-2.6). `createdAt` (`Instant`) = when the system saved the row, set by the system. They differ for batch files, cut-off times, late messages, retries. A day needs no time of day and no time zone.

### Business reference *(2026-10-30)*

The calling service's ID of the real event (e.g. `TRF-2026-000777`), up to 100 characters. **Not unique** (a hold and its settlement share it); used to search (BR-7.2) and kept on a reversal (BR-4.2). The ledger's own ID is the separate `journalEntryId`.

### Enums: store by name, not by position *(2026-10-30)*

By position (ordinal), inserting a value in the middle changes what every old row means with no error: with `DEPOSIT, TRANSFER_INTERNAL, FEE` stored as 0, 1, 2, inserting `REVERSAL` second turns old fees into transfers and old transfers into reversals. Rows are immutable, so they can't be fixed. By name, insertion is harmless. Rule: `EnumType.STRING`. Also: `REVERSAL` is in `BusinessType`; FR-2 rejecting it is a service check (BR-2.5).

## Resilience

### What is jitter? *(2026-10-18)*

A random spread added to retry delays. Without it, 1,000 clients that failed at the same moment all retry at the same moment again (a **retry storm**) and knock the service down a second time. It comes back when `account-service` calls `ledger-service` with Resilience4j retries.

---

## Docker and Compose

### Image, container, Compose *(2026-10-25)*

An **image** is the packaged, read-only program (`postgres:17`); a **container** is that image running. One image can run as many containers; deleting a container never deletes the image. **Compose** is a `compose.yaml` file that describes which containers to run; `docker compose up` starts them all. Source: docs.docker.com → "What is an image?", "What is a container?".

### Why a deleted container loses its data, and the volume *(2026-10-25)*

A container writes into its own thin layer, deleted with the container. A **volume** is a folder Docker keeps outside the container and mounts into it (Postgres: `/var/lib/postgresql/data`). `down` keeps volumes; `down -v` deletes them (empty database, not zero rows).

### Environment variables of the Postgres image *(2026-10-25)*

`POSTGRES_PASSWORD` (required), `POSTGRES_USER` (default `postgres`), `POSTGRES_DB`. Read **only on the first start** with an empty data folder; with an existing volume, changing them does nothing (the password lives in the data files). Change it with `ALTER USER`, or `down -v` in dev. Source: hub.docker.com/_/postgres.

### Ports: `HOST:CONTAINER` *(2026-10-25)*

`5433:5432`: Docker waits behind Mac port 5433 (left) and passes the traffic to port 5432 inside the container (right, fixed by Postgres). The app on the Mac uses `localhost:<left number>`. `localhost` always means the machine the program runs on; a container is its own machine. If something on the Mac already holds 5432, pick another left number. Source: docs.docker.com → "Published ports".

### How containers and the outside reach each other *(2026-10-25)*

Compose puts all services of one file on a private network. From **outside** (Postman, IntelliJ, pgAdmin on the Mac): `localhost:<left number>`, needs a published port. **Container to container**: `<service name>:<right number>`, no mapping needed. `localhost` inside a container means that container itself, never the Mac and never another container. So the same app needs `localhost:5433` when it runs on the Mac and `postgres:5432` when it runs in Compose; keep the URL in configuration. Source: docs.docker.com → Compose → "Networking in Compose".


### Started is not ready: the health check *(2026-11-01)*

A container counts as "started" in under a second. The database inside needs a few more seconds before it accepts connections. `depends_on` with `condition: service_started` waits only for the first moment, so the app can start too early and crash. A health check fixes it: Postgres ships `pg_isready`, and Compose runs it every few seconds (`test`, `interval`, `timeout`, `retries`). The app then uses `condition: service_healthy`, which needs the long form of `depends_on` (the name becomes a key with the setting under it). Source: docs.docker.com → Compose file reference → `healthcheck` and `depends_on`.

### `up --build` builds the image, not the jar *(2026-11-01)*

Our Dockerfile copies the jar from `target/`. Docker never runs Maven. After any change in code or `pom.xml`, run `./mvnw package` first, then `docker compose up --build`. If you skip the first step, Docker copies the old jar again. This really happened: the old jar had no Flyway, the app started in 0.3 s, did nothing, and exited with code 0 (a clean exit is not proof that the work was done).

### `build:` and relative paths *(2026-11-01)*

`build:` takes a **folder**, not a file. The dot `.` means "the folder of the compose file". A relative path works on every machine; a full path like `/Users/...` works only on the machine that wrote it. The folder after `build:` is also the place where `COPY` looks for files (the "context"). The long form splits it: `context:` and `dockerfile:`. On a real server the image is usually built once by the pipeline and pulled with `image:`.

### `.env` and `${...}` in Compose *(2026-11-01)*

Compose reads a file named `.env` that sits next to `docker-compose.yml` and fills every `${NAME}`. A variable set inside one service is **not** visible to `${...}` in another service. `.env` holds real values, so it stays in `.gitignore`. Only Compose reads it, not IntelliJ, so `application.yml` uses `${NAME:default}` for the Mac. `docker compose config` prints the final file with all values filled in. Real secrets later come from Vault.

### Why the database settings appear in two files *(2026-11-01)*

The app runs in two places. On the Mac it uses `localhost:5432`, from `application.yml`. In a container it uses `postgres:5432`, from the environment variables in compose. An environment variable wins over the file. Placeholders keep one source for the values.

## Spring Boot and the database

### The JDBC URL *(2026-11-01)*

Shape: `jdbc:postgresql://host:port/database`. The start (`jdbc:postgresql`) picks the driver. Each driver recognizes only its own prefix. `http://` is wrong, because Postgres does not speak HTTP. The database name must be spelled exactly as in `POSTGRES_DB` (`ledger_service`, not `ledger-service`).

### Which dependencies the database needs *(2026-11-01)*

`spring-boot-starter-flyway` (runs Flyway at startup, brings the JDBC starter and the Hikari pool), `flyway-database-postgresql` (Flyway knows Postgres), and `org.postgresql:postgresql` with scope `runtime` (the code never imports it, so it is needed only when the app runs). Do not set versions: Spring Boot's parent pom does. Check with `mvn dependency:tree`. Spring Boot 4 renamed starters: use `spring-boot-starter-webmvc`, because `spring-boot-starter-web` is deprecated. Check Maven Central or the docs table, not old tutorials.

### Profiles *(2026-11-01)*

`application.yml` holds what all environments share. `application-<profile>.yml` holds only what differs. Create `local` now, and `dev`, `preprod`, `prod` when they exist. Real passwords never go into these files.

### The Maven wrapper *(2026-11-01)*

The wrapper pins the **Maven** version (not Java) for everyone: your Mac, the server and the pipeline. `.mvn/wrapper/maven-wrapper.properties` is the file that holds the version, so `.mvn` stays committed. `git rm` and similar commands act on the folder you stand in: type `pwd` first.

### Code or `application.yml`? *(2026-11-01)*

Ask what the file is **for**. `application.yml` (and `.env`, later Vault) holds values that are **different in different places** while the code stays the same: the database address (`localhost` on the Mac, `postgres` in Docker), the password, the pool size. Change the file and nothing is rebuilt. A value that is the same everywhere and changes only when the code changes belongs **in the code**. Example: the API version prefix `/api/v1`. It describes the shape the code returns. If someone edited it in a yml file to `/api/v2`, the code would still return the `v1` shape under a false label, and callers would trust it. One sentence: the yml is for values that change when you move the app; the version changes only when the code changes.

## REST API

### Synchronous calls *(2026-11-01)*

All six ledger endpoints are synchronous: the caller waits, and "201" means the data is saved. Async belongs after the commit: the Kafka event "money moved" (FR-10) is async, the `POST` is not.

### Idempotency key: header, not body *(2026-11-01)*

The key is information about the request, not business data, so it goes in the header `Idempotency-Key`. Then the body can be compared as it is. A missing or empty key gives `400` and nothing is processed. `POST /accounts` has no key, because the unique `code` does the same job.

### DTO and record *(2026-11-01)*

Never use the `Account` model as the request: the caller could send a balance. A separate class (a DTO) holds only the fields the caller may send. A **record** fits, because a request is only data and never changes. A missing JSON field arrives as `null`.

### `boolean` vs `Boolean` in a request *(2026-11-01)*

A primitive `boolean` turns a missing field into `false`, so "forgot" and "false" look the same. That hides a caller's bug, and it blocks later changes: a new default that applies only to missing fields, or making the field required. A wrapper `Boolean` keeps `null` for "missing". It is worse for numbers: a missing primitive `long amount` silently becomes `0`, and the caller gets "amount must be above 0" instead of "amount is required". Rule: request fields use wrapper types.

### Checks at the door and in the service *(2026-11-01)*

Ready-made annotations (Bean Validation: `@NotBlank`, `@NotNull`, `@Size`, `@Pattern`) go on the record fields, and `@Valid` in the controller makes Spring check them before the method runs. Failed checks become the standard error through one error handler (`@NotBlank` gives `REQUIRED`, `@Pattern` gives `INVALID_FORMAT`). Custom annotations only for rules the ready ones cannot say (a real ISO currency, one of five types), and only after a service check proves too repetitive. Shape checks (one field) sit on the record. Business checks (several facts, the database) sit in the service. Needs the dependency `spring-boot-starter-validation`.

### Adding a field to a request later *(2026-11-01)*

Add it as optional: an old caller omits it, the record gets `null`, the service treats `null` as the default. Change the table with a new Flyway file and a nullable column. Make it required only after every caller sends it. Details: FRD §8.5.

### API version in the URL, and where to keep it *(2026-11-01)*

`/api/v1` is a promise: this shape works like this and will not break. A breaking change becomes `/api/v2`, while `v1` keeps running until callers move (FRD §8.5). `v1` must be in the URL from day one: adding it later changes every URL, which breaks every caller. Keep the prefix in one `static final` constant in a small `final` class (`ApiPaths`), because annotation values must be known at compile time and the prefix repeats in every controller. The rest of the path (`/accounts`) stays as text in the controller next to its method, so reading the controller shows the whole URL. Spring Framework 7 also has built-in API versioning; we do not need it in Phase 1.

### `protected` and subclasses *(2026-11-02)*

A subclass is a class that extends another (`class Dog extends Animal`). A `protected` member is visible in the same package **and** in subclasses, even from another package. A class that is in another package and does not extend it cannot use it. So a constant used by controllers from another package must be `public`. A class that only holds constants is also `final` with a private constructor, so nobody can extend or create it.

### Proxy, and why a service does not put its own name in its URLs *(2026-11-02)*

A proxy (Nginx for us, at the server stage) is a program in front of the services. Outside callers talk to one address. The proxy reads the service name in `/api/v1/<service>/...` and passes the request to the right service, without the name: `/api/v1/accounts`. The ledger's controller writes only `/api/v1/accounts`. Reasons: callers know one address; if a service moves or is renamed, one proxy rule changes and no controller does; HTTPS and request limits are handled in one place. Right now there is no proxy: we call `localhost:8080/api/v1/accounts` directly. Decision of 2026-10-17 (Nginx now, Traefik on k3s).


## Database design

### Normalization *(2026-11-02)*

Normalization means: one fact lives in one place, and tables point to each other by ID. Test: ask of each table, "does any fact live in two places?" Our `posting` stores `account_id`, not a copy of the account's code or currency. Change the account once and every posting sees it. The bad version copies the account code into every posting row: renaming it means updating a million rows, and missing one makes the data disagree. V1 to V4 already follow this. Rule: normalize first, and denormalize only when a measured pain says so.

### Denormalization, replica, sharding *(2026-11-02, to experience later)*

Owner wants to live each one with a real case. Denormalization: NST-11 (stored balance column or sum of postings; FR-9 catches disagreement). Replica: the Postgres stage later (CloudNativePG). Sharding: probably theory only; the closest real case is the busy account `BANK:FEES`.

## Spring MVC: errors and the request path *(2026-11-05)*

- **Stable `code` vs `message`:** programs read the `code`, humans read the `message`. Fixing a typo in the text breaks nobody. Renaming a `code` breaks every caller.
- **Path of a request:** servlet `Filter`s → `DispatcherServlet` → `HandlerMapping` (finds the controller method) → `HttpMessageConverter` (reads the JSON body) → `@Valid` → controller method.
- **Four checks before the controller, each throws its own exception:** unknown URL `NoResourceFoundException`; wrong method `HttpRequestMethodNotSupportedException`; unreadable body `HttpMessageNotReadableException`; failed `@Valid` `MethodArgumentNotValidException`. One handler for each.
- **`@RestControllerAdvice`** on a class watches all controllers. Methods inside use `@ExceptionHandler(SomeException.class)`. One door for errors = one shape. No `try/catch` in each controller.
- **Handler** = a method that deals with one situation when it happens.
- **Hidden point:** `@RestControllerAdvice` only catches what is thrown inside `DispatcherServlet`. An exception from a `Filter` (for example security) never reaches it. We need a separate answer there when security comes.
- **Suggestion:** `ResponseEntityExceptionHandler` is Spring's base class with about 15 default handlers. We write our own handlers first to learn; extending it is shorter but its default bodies can hide cases.
- **Git:** `origin/main` is a note on my laptop of GitHub's `main` at the last contact, not GitHub itself. `[ahead N]` = push; `[behind N]` = pull. `push` sends up, `pull` brings down, `fetch` only updates the note. `pull` and `push` act on the branch I stand on. A new branch has no `origin/...` partner until the first push.

## UUID, Lombok and packages *(2026-11-05)*

- **UUID in Postgres** is stored as 16 bytes (type `UUID`), not text. The dashes are only how it is shown. Use `java.util.UUID` in Java; a `String` can fail to compare with a `uuid` column.
- **Nothing is incremented for a UUID.** It is random; someone must create it. We chose **the app** (`UUID.randomUUID()`): Java knows the id before the `INSERT`. The database can also make it (`DEFAULT gen_random_uuid()`, then `RETURNING` to read it back). A `DEFAULT` is only a safety net: the app can still send its own id.
- **Random v4 vs time-ordered v7:** random ids land in random places in the index, which is slower with millions of rows. `uuidv7()` exists in Postgres 18 (we run 17); Java 25 has no built-in v7. Measure first. A v7 id shows the creation time. A major Postgres upgrade cannot reuse an old data folder.
- **Auto increment vs UUID:** auto increment when the id is private and one database makes it; UUID when the id is public (URLs, `/journal-entries/42` can be guessed) or made in several places.
- **A handler that returns a plain object answers `200`.** Set the status on purpose (`ResponseEntity` or `@ResponseStatus`).
- **Lombok is a build-time tool,** not a run-time library. It changes the code while `javac` compiles. It must be in `<dependencies>` (the annotation) **and** in `annotationProcessorPaths` of `maven-compiler-plugin` (the processor). Since JDK 23 `javac` no longer runs processors found on the classpath by itself. Scope `provided` keeps it out of the jar. The version comes from the Boot parent (`${lombok.version}`).
- **`@NoArgsConstructor(access = AccessLevel.PRIVATE)`** makes a class that cannot be created (constants class). Plain Java: `private ApiPaths() {}`. A public record cannot have a private constructor.
- **Build vs compile:** `compile` is one step; the build is compile, test, package.
- **`@SpringBootApplication` scans only its own package and below.** A `@RestControllerAdvice` outside `com.nostro.ledger` is silently ignored.
- **Record vs class:** a record is for data made once and only read (immutable, JSON works, `equals` by content). A class is for objects that change. A record's compact constructor can protect a field (for example `details` never `null`).
- **Field names in JSON come from the Java names:** `timeStamp` becomes `"timeStamp"`, not `"timestamp"`.
- **Packages:** the error classes live in `com.nostro.ledger.error`. The common classes must not import ledger classes, so they can move to a shared library later (NST-38).

## Testing *(2026-11-09)*

### Stub and mock (test doubles)

A **test double** is a fake object that stands in for a real one in a test, so the test does not need the real thing (a database, another service). Two kinds matter most:

- **Stub:** a fake that **gives back** a prepared answer. You decide the answer before the test runs. Example: a fake repository that returns account `CUST:1` when asked. The test then checks the **result** of the code.
- **Mock:** a fake that **records** how it was called. After the test, you ask it what happened. Example: "was `save` called exactly once?" The test checks the **behaviour** of the code.

One-line difference: a stub **feeds** the code under test; a mock **watches** it.

In Mockito both come from `@Mock`: `when(...).thenReturn(...)` uses it as a stub, `verify(...)` uses it as a mock. Other doubles: a **fake** is a small working copy (an in-memory list instead of a database); a **spy** is a real object that also records calls.

Rules: never fake the class you are testing; do not fake simple value classes (`Account`, `BalanceDto`); use `verify` only for an effect the code must cause but does not return (saving). Too many `verify` calls make tests break when code moves inside.

Our case: in `AccountServiceTest`, `AccountService` is real and `AccountRepository` is a Mockito double. `save` returns `void`, so no stub is needed; one `verify` checks the account was saved.

### Test constants *(2026-11-10)*

Repeated test values live in `TestConstants` (package `support`), apart from `TestData`, because unit, integration and component tests all read them.

- Name a constant by its **role**, not its value: `DEFAULT_CURRENCY`, not `PLN`. If the value changes, the name still tells the truth.
- A value goes in only if **more than one** test class uses it. Otherwise it becomes a dumping ground.
- Constants are fine for **inputs** and for values the code passes through unchanged.
- Values the code **calculates** (`"DEBIT"`, `"0.00"`) are written as plain literals in the assertion, taken from the FRD. If the expected value comes from the same logic as the code, a bug is on both sides and the test still passes.

### Static data and slow builds *(2026-11-10, interview question)*

The question: "Tests run fine on a laptop. On Jenkins the full run gets slower and slower and sometimes crashes. Why could static data be the cause?"

1. The **garbage collector (GC)** frees an object only when nobody can reach it anymore.
2. A local variable is gone when its method ends, so its object can be freed.
3. A **static field** belongs to the class, and the class stays loaded until the JVM stops. What it holds is always reachable, so it is **never freed**.
4. If tests keep adding to a `static List` or a static cache and never clear it, it grows with every test.
5. Memory fills up. The GC runs more and more often but frees almost nothing. The program spends its time cleaning, not working: the build is slow. In the end: `OutOfMemoryError`.
6. You only see it on Jenkins, because it runs **all** tests in one JVM. A laptop run of one class keeps the list small.

Two more costs of mutable static state: tests depend on each other (one test sees another's data, so they pass alone and fail in the full run, "flaky tests"), and the suite cannot run in parallel.

Rule: **static and immutable is fine** (`static final String DEFAULT_CURRENCY = "PLN"`). **Static and mutable is dangerous.** Our `TestData` is safe: every method builds a new object and stores nothing.

## Annotations from scratch *(2026-11-15, interview topic)*

**What it is.** An annotation is a label on code (a class, a field, a method, a parameter). `@Size(max = 100)` on `code` says "this field: at most 100". The label does **nothing by itself**. Someone must read it.

**Who reads the label** (this is the key interview point):
1. The **compiler**: `@Override` makes `javac` check that you really override a method.
2. A **build-time tool** (annotation processor): Lombok reads `@Getter`, `@Builder` while compiling and writes the extra code. After the build, Lombok is not needed.
3. The **running program**, through **reflection** (a program looking at its own classes while it runs): Spring reads `@RestController`, `@Valid`; Hibernate Validator reads `@Size`.

**How to write one.** `public @interface ValidEnum { ... }`. Its attributes look like methods: `String message() default "{NOT_ONE_OF}";`, `Class<? extends Enum<?>> enumClass();`. An attribute with `default` is optional. An attribute named `value` can be written without its name (`@RequestMapping("/x")`). Values must be **known at compile time** (a constant): this is why `ApiPaths` is a `static final` class.

**Labels on labels (meta-annotations):**
- `@Target`: where the label may go (`FIELD`, `METHOD`, `TYPE`, `PARAMETER`, `RECORD_COMPONENT`). A record field needs `RECORD_COMPONENT`.
- `@Retention`: how long the label lives. `SOURCE` = gone after compiling (`@Override`, Lombok). `CLASS` = stays in the `.class` file, but is not readable while running (the default). `RUNTIME` = readable by reflection (Spring, validation). **If a runtime tool must read it, it needs `RUNTIME`.**
- `@Constraint(validatedBy = ...)`: from Bean Validation. It links our label to the class that does the check.
- Others, short: `@Documented` (shows in Javadoc), `@Inherited` (subclasses get it), `@Repeatable` (same label twice).

**Our `@ValidEnum`, in order:**
1. The request arrives. `@Valid` in the controller starts validation.
2. Hibernate Validator finds `@ValidEnum` on `type`, and creates `ValidEnumValidator` (once).
3. `initialize(annotation)` runs once: it reads `enumClass` from the label and builds the text of allowed values.
4. `isValid(value, context)` runs for every request. `true` = good. `false` = bad.
5. On `false`, the message key `{NOT_ONE_OF}` is looked up in `ValidationMessages.properties`; `{values}` is filled with `addMessageParameter`.
6. Our error handler turns it into `details` (`violation` from `getMessageTemplate()`).

**Jakarta vs Hibernate.** Jakarta Bean Validation is only the spec (`@NotBlank`, `ConstraintValidator`). Hibernate Validator is the engine that runs it (it has extras like `addMessageParameter`). It is not Hibernate ORM.

**Spring's use.** `@Component` / `@Service` / `@RestController`: Spring scans the classes at start-up and creates the objects. `@Transactional` works through a **proxy** (a wrapper around the object). Hidden trap: a method that calls another method **of the same class** skips the proxy, so `@Transactional` on the second one does nothing. A `private` method is also not reached.

**One-sentence answers for an interview:**
- "An annotation is metadata. It has no behaviour; a compiler, a build tool or reflection reads it."
- "`@Retention` decides who can see it: `SOURCE` compiler only, `CLASS` the file, `RUNTIME` the running program."
- "Lombok works at compile time; Spring and validation work at run time with reflection."
- "Cost of reflection: slower start-up, and native images (GraalVM) need extra hints."

## `Optional` *(2026-11-22, learn its methods step by step in NST-10)*

**Why we use it.** `findByCode(String code)` returns `Optional<Account>`, not `Account`. A search can find nothing. With a plain `Account` the "nothing" is `null`, and the caller can forget the check and get a `NullPointerException` later. `Optional` puts "maybe nothing" into the type, so the compiler and the reader both see it.

**Methods to learn (taught one at a time, when the code needs them):**
- `isPresent()` / `isEmpty()`: is there a value?
- `get()`: gives the value, but throws `NoSuchElementException` if empty. Avoid it.
- `orElseThrow(...)`: value, or throw our own exception. Fits "old account must exist".
- `orElse(x)` / `orElseGet(supplier)`: a default. `orElse` always builds `x`; `orElseGet` builds it only when empty.
- `map(...)` / `flatMap(...)`: change the value inside, if there is one.
- `filter(...)`: keep the value only if a rule is true.
- `ifPresent(...)` / `ifPresentOrElse(...)`: do something with the value.

**Hidden points (interview):** `Optional` is for return types only, not for fields, not for method parameters. Never return `null` from a method whose type is `Optional`. Never call `get()` without a check.

## Checked and unchecked exceptions, `throws` *(2026-11-22, NST-10)*

**The tree.** `Throwable` has two branches: `Error` (the JVM is broken: `OutOfMemoryError`; never catch) and `Exception`. Under `Exception`: **checked** = `Exception` and its children except `RuntimeException`; **unchecked** = `RuntimeException` and its children.

**Checked (compile-time).** The compiler forces you to deal with it: `try/catch` or `throws` in the method signature. Examples: `IOException`, `SQLException`. Use idea: the caller can realistically recover (file missing, try another file).

**Unchecked (run-time).** The compiler does not care; no `throws` needed. Examples: `NullPointerException`, `IllegalStateException`, `DuplicateKeyException`. Use idea: a bug, a broken rule, or an error that a central handler deals with.

**`throws`.** It is a warning in the method signature: "this method can throw X; my caller must handle it". Only checked exceptions need it.

**Modern practice.** Business exceptions are unchecked (`extends RuntimeException`). Reason: checked ones spread `throws` through every layer and the middle layers can do nothing with them. Spring itself turns the checked `SQLException` into the unchecked `DataAccessException` family. Our `AccountCodeConflictException` is unchecked; `GlobalExceptionHandler` is the one place that deals with it.

**Hidden points (interview):**
- `@Transactional` rolls back **only on unchecked exceptions and `Error`** by default. A checked exception commits the transaction! Fix: `@Transactional(rollbackFor = Exception.class)`.
- Never swallow: an empty `catch` hides the problem. At least log it or rethrow.
- When you catch one exception and throw another, pass the old one as the **cause** (`new X("text", ex)`), or the stack trace of the real problem is lost.
- Do not catch `Exception` or `Throwable` broadly; catch the one you expect.
- Do not use exceptions for normal flow when a simple `if` or an `Optional` does the job. Our duplicate-key catch is allowed because the database is the only safe judge of "first".

## Testing validators *(2026-12-14, NST-25)*

- **Simple validator** (`CurrencyValidator`): call `isValid(value, null)` directly. No Spring, no mock.
- **Validator that needs `initialize` and a context** (`ValidEnumValidator`): run the real Bean Validation `Validator` on a tiny record that carries the annotation: `Validation.buildDefaultValidatorFactory().getValidator().validate(obj)`. It returns a `Set<ConstraintViolation>`: **empty = valid**. Picture: annotations are sticky notes; the `Validator` is the one who reads them and runs each check. In the app, `@Valid` asks Spring to do the same.
- **Package-private method** (`isNegativeAllowedOnlyForBankAccount`): put the test in the **same package** (`src/test/java/.../dto`). No need to make it `public`.
- **`@ParameterizedTest`** runs one test with many inputs: `@EnumSource(AccountType.class)`, `@ValueSource(strings = {...})`, `@NullSource` (no brackets). Never together with `@Test` (`ParameterResolutionException`).
- **One row, one reason:** test `SAVINGS` (unknown) and `asset` (lower case) separately, not `Savings` (both at once).
- **Weak test trap:** build the object from the parameter and validate **that** object, not a fixed value.

## Exception handlers *(2026-12-15, NST-23, interview topic)*

- `@ControllerAdvice` on a class = "help all controllers". `@ExceptionHandler(X.class)` on a method = "I build the answer when X flies out".
- Some exceptions come from **Spring itself**, before the controller: broken JSON (`HttpMessageNotReadableException`), wrong method (`HttpRequestMethodNotSupportedException`), not JSON (`HttpMediaTypeNotSupportedException`), unknown URL (`NoResourceFoundException`). Spring still looks for a handler first.
- **The closest match wins:** a handler for `Exception` only gets what no specific handler takes, so a catch-all is safe.
- **The cause inside (envelope):** `HttpMessageNotReadableException` is only the envelope. `ex.getCause()` is the real reason from Jackson: `UnexpectedEndOfInputException` (broken JSON), `null` (no body), `InvalidFormatException` (wrong type, a child of `MismatchedInputException`). Check the **family** with `instanceof`. Spring Boot 4 uses Jackson 3: `tools.jackson...` imports.
- **Never send the parser's text** to the caller: it shows Java class names and the caller's values.
- **`405` must send `Allow`** (RFC 9110). `ex.getSupportedHttpMethods()` + `ResponseEntity...allow(...)`.
- **No message for every code:** `NOS1002/1003/3001/4001` have `details: []`; the HTTP status and the code say everything, and the error table explains the code.

## Logging *(2026-12-15)*

- **Levels, top to bottom:** `ERROR` (a human must act), `WARN` (odd, the app coped), `INFO` (normal milestones), `DEBUG` (while hunting a bug), `TRACE`. The setting prints that level **and everything above it**; default `INFO`. Change it in `application.yml`, no code.
- `@Slf4j` (Lombok) gives a field `log`. `log.error("Unexpected failure", ex)`: the exception goes **last**, with no `{}` for it, and prints the stack trace. If the only argument is an exception, `{}` stays empty and the stack trace is printed below.
- Use `{}` placeholders, not `+`. Never log secrets or personal data. Log **or** throw, not both.
- **The catch-all must log**, or a 500 leaves nothing to investigate. The answer stays short and safe; the log has the full story.
- **Logs vs monitoring:** a log is the black box, read after the fact. Monitoring is the warning light: counts (e.g. "500s per minute") that send an alert. Later with Actuator.
- A Docker container keeps the code it was built with: rebuild after every change. `docker logs --tail 30` shows only the last 30 lines; your line may be higher up.

## Query speed *(2026-12-17, FRD §9.2, interview topic)*

- **Index** = a sorted list of some columns with a pointer to each row. `Seq Scan` reads the whole table; `Index Scan` jumps. `UNIQUE` creates an index by itself.
- **PostgreSQL does not index foreign keys by itself.** `posting.journal_entry_id` needs its own index.
- **Keyset (cursor) paging, not `OFFSET`:** `OFFSET 100000` reads 100,000 rows and throws them away.
- **Column order in an index matters:** `(account_id, created_at, position)` keeps one account's postings together and sorted by time.
- Every index makes writes slower. Add one only for a query that exists.
- Prove speed on **realistic data** with `EXPLAIN ANALYZE`; with 100 rows PostgreSQL may skip the index on purpose. `pg_stat_statements` shows which queries cost the most total time.
- **Hot account:** a row that almost every transaction locks becomes a queue. Keep locks short; split only after measuring.
- **One slow query can take the whole service down:** it holds the database connections, the pool runs empty, and even fast requests fail (cascading failure).
- Money decisions read the **main** database, never a replica (a replica is a little behind).

## Reading a request body: Spring and Jackson *(2026-12-18, NST-23, interview topic)*

- **The path:** `DispatcherServlet` finds the controller method. For `@RequestBody`, Spring picks an `HttpMessageConverter` by the `Content-Type`; for JSON in Spring 7 (Spring Boot 4) it is `JacksonJsonHttpMessageConverter` (Jackson 3). Jackson works in two stages: **read the text** (is it valid JSON?) and **fill the Java object** (does each value fit its field type?).
- **Broken JSON** fails the first stage: `UnexpectedEndOfInputException` (family `StreamReadException`). **A wrong type** (`"allowNegative": "yes"`) fails the second stage: `InvalidFormatException` (family `MismatchedInputException`). **No body:** no Jackson error at all, so the cause is `null`.
- Spring wraps Jackson's exception in `HttpMessageNotReadableException` (the envelope; Jackson's exception is the letter inside). The controller method is never called.
- **Jackson stops at the first problem.** One request gives one exception, so one `details` item; whichever problem comes first in the text wins.
- **`@Valid` never runs** when the body can't be read: there is no object to check. That's why these cases answer `NOS1001`, never `NOS1000`.
- `ex.getCause()` comes from Java itself (`Throwable`). `x instanceof Type name` is Java's pattern matching (Java 16): it checks the type and, if true, gives a ready variable `name` of that type, so no cast is needed. `null instanceof X` is `false`, never a `NullPointerException`.
- `mismatch.getPath()` returns `List<JacksonException.Reference>`: one step per JSON level, like a folder path. `getPropertyName()` gives the field name. For a list step (`postings[1]`) `getPropertyName()` is `null` and `getIndex()` gives the position: handle that when entries are checked (NST-13).
- **`Stream.toString()` doesn't print the items.** A stream is a pipeline (an instruction), not a list, so it prints its own class name and address (`ReferencePipeline$Head@3dc18938`). Turn each item into text with `map(...)` and glue them with `collect(Collectors.joining("."))`.

## Tools, Git and Jira *(2026-12-18)*

- `./mvnw` alone fails with "No goals have been specified": Maven needs a goal, for example `./mvnw test`. The app itself runs with `docker compose up --build` in `ledger-service`, and Docker Desktop must be running first.
- **Jira links a branch, a commit or a PR only by the exact key:** `NST-23`, never `NST-023`. Branch name = the Jira key.
- **Rebase onto a new `main`:** when another PR merges first, move your branch so it starts after those commits, as if you had started today. Fix the conflicts on your own machine, then push. Your PR then contains their code too.
- `.github/pull_request_template.md` is the PR template: GitHub pastes it into every new PR description.
- Bruno shows dark mode via Preferences (`Cmd + ,`) → Display → Theme.

## Cards *(2026-12-18, see the discussion doc)*

- Everything in detail (card payment life, ISO 8583, PCI DSS, processors like Pismo, the accounting, two-phase holds, the phase plan) is in `docs/discussions/2026-12-18-cards-and-card-processors.md`.
- A card payment has three steps: **authorization** (seconds; the money is held), **clearing** (the final amount, a day or more later), **settlement** (banks pay each other once a day, minus the interchange).
- A normal card payment is **declined** when the money isn't there (code `51`); nothing is held or booked. Only the rare "can't say no" cases (an offline payment, a tip above the hold, stand-in) may push a balance below 0 (FRD BR-8.9). That is a debt to collect, not an overdraft.
- The ledger keeps **one record per hold** (FRD FR-8), so it can give back or take exactly one payment's money: the taxi, not "20 of the 60".

## Checking a journal entry *(2026-12-21, NST-13, interview topic)*

- **`@Valid` goes one level deeper, never more by itself.** `@Valid` on the controller checks only the fields of `JournalEntryRequest`. To check each `PostingsDto` and its `AmountDto`, put `@Valid` on `postings` and on `amount` too. Without it, `"12.345"` passes silently.
- **`@NotBlank` is only for text**; on an object or a list use `@NotNull`. `@NotBlank` on `AmountDto` fails at runtime (`UnexpectedTypeException`, so `500`) as soon as Bean Validation reaches it. Each annotation answers one question; their order doesn't matter.
- **`@Size` and `@PastOrPresent` let `null` pass**, so a required field also needs `@NotNull`.
- **A field checked by `@ValidEnum` must be `String`.** With the enum type, Jackson converts first and an unknown value answers `NOS1001 WRONG_TYPE`, not `NOS1000 NOT_ONE_OF`.
- **An annotation option is a method in the `@interface`** (`String[] exclude() default {};`). The validator reads it itself in `initialize(...)`, as it reads `enumClass()`. `default {}` keeps old users working.
- **`@AssertTrue` runs only on getter-style methods** (`isX()` / `getX()`): `isDecimalsMatchingCurrency()`. A rule that must answer `422` (BR-2.4) is not a Bean Validation rule: Bean Validation always ends in `400`. It goes in the service and throws its own exception, and a handler gives `422 LDG1002`.
- **Decimals of a currency:** `Currency.getInstance("PLN").getDefaultFractionDigits()` gives `2`; `new BigDecimal("12.345").scale()` gives `3`.
- **Streams:** `.filter` keeps or drops whole items; `.map` swaps each item for one part of it (after `.map(PostingsDto::side)` the amount is gone). `BigDecimal::new` is short for `v -> new BigDecimal(v)` (a constructor reference). Nothing runs until a terminal operation (`toList()`, `reduce(...)`); `toString()` on a stream doesn't run it.
- **Money sums:** `.reduce(BigDecimal.ZERO, BigDecimal::add)`. `.sum()` exists only for `int`/`long`/`double`, and `double` is forbidden for money (NFR-2).
- **Compare `BigDecimal` with `compareTo(...) != 0`, never `!=`.** `!=` compares objects, not values. (`equals` also compares the scale: `30.0` vs `30.00` is `false`.)
- **Balanced per currency:** list the currencies (`distinct().toList()`), then a loop: per currency, sum D and sum C with a two-part filter (`side && currency`), and throw with that currency.
- **Allowed lists (currencies, limits) are read locally, never by an API call on every request.** Decided in the multi-market design (idea 3): the **currency list stays static config**, `application.yml` now (NST-29), one profile per market (NST-33). **Limits** that change often go to a table with `valid_from` plus a Caffeine cache refreshed every few minutes (NST-41). A cache answers from memory; a change shows up after the next refresh. A remote call per request would stop the ledger whenever the other service is down (two services at 99.9% each give about 99.8% together).
- **Two kinds of "currency" in other services:** the ISO code itself (code, decimals) comes from the language library in every service (`java.util.Currency` in Java, `Intl.NumberFormat` in Node.js), so there is nothing to share. The market's **allowed list** is one business fact: it lives in the cell's market profile, and every service in the cell that needs it reads the same file at startup (on k3s: one ConfigMap per cell).

## Fail fast vs fail-safe *(2026-12-26, NST-13, interview topic)*

- **Fail fast (the rule):** when something is wrong, stop at once, at the first place you can notice it, with a clear error. Don't carry bad data further. The error then shows up close to its cause. In Nostro: Bean Validation refuses `"12.345"` PLN at the door with `400`; `setScale(..., RoundingMode.UNNECESSARY)` throws instead of rounding money; `Objects.requireNonNull(x)` stops a `null` at the top of a method.
- **Fail-fast iterator** (`ArrayList`, `HashMap`): if the collection changes while you loop over it, the next step throws `ConcurrentModificationException`.
- **Fail-safe iterator** (`CopyOnWriteArrayList`, `ConcurrentHashMap`): no exception. It loops over a copy or a snapshot, so it may not see the change.
- **Bean Validation is not fail fast, on purpose.** It runs every check on the object and collects all failures, so the caller can fix everything in one go. The checks don't know about each other: `@AssertTrue isDecimalsMatchingCurrency()` still runs after `@ValidCurrency` has refused `XYZ`. `Currency.getInstance("XYZ")` throws `IllegalArgumentException`, Hibernate Validator wraps it in `ValidationException`, and the caller gets `500`. So each check handles bad input itself: the decimals check returns `true` for an unknown currency ("not my check"), and `@ValidCurrency` reports the real error.
- **`hibernate.validator.fail_fast`** stops at the first failed check. Not used: the caller would see one error at a time, and the order of checks isn't guaranteed, so the crash can still happen.
- **`anyMatch` vs `allMatch`:** `anyMatch` = at least one item matches (right for "is this code a known currency?"); `allMatch` = every item matches (always `false` against ~300 currencies). On an empty list `anyMatch` is `false` and `allMatch` is `true`.

## From a failed check to the error answer *(2026-12-27, NST-13, interview topic)*

**The path:** an annotation fails → Hibernate Validator makes a `ConstraintViolation` → Spring turns it into a `FieldError` → Spring throws one of two exceptions → `GlobalExceptionHandler` makes one pile per field, picks one error per pile, and writes one `ErrorDetail` per field.

**Sample 1: one field fails two checks.** `POST /api/v1/accounts` with `"code": ""`. Hibernate runs every annotation on `code`:

```java
@NotBlank(message = "{REQUIRED}")                                // "" is blank → fails
@Pattern(message = "{INVALID_FORMAT}", regexp = "[A-Z0-9:_-]+")  // "" has no character, "+" needs 1 → fails
@Size(message = "{TOO_LONG}", max = 100)                         // length 0 ≤ 100 → passes
String code
```

Spring's flat list of errors:

```
FieldError(field = "code", code = "NotBlank", template = "{REQUIRED}")
FieldError(field = "code", code = "Pattern",  template = "{INVALID_FORMAT}")
```

- `field`: `getField()`. In a nested body it is a path: `postings[0].amount.currency`.
- `code`: `getCode()`, the annotation's name without `@`. The handler looks for `"ValidCurrency"` to answer `LDG1001`.
- `template`: the annotation's `message`. It is not a getter of `FieldError`: Spring keeps the original `ConstraintViolation` inside, and `violationOf(err)` reads `err.unwrap(ConstraintViolation.class).getMessageTemplate()` and drops the `{ }` → `REQUIRED`.
- The text for the caller: `getDefaultMessage()` → `A value is required.` (from `ValidationMessages.properties`).

Piles, with `groupingBy(FieldError::getField)`:

```
"code" → [ FieldError {REQUIRED}, FieldError {INVALID_FORMAT} ]
```

`bestError(pile)` uses `VIOLATION_PRIORITY = [REQUIRED, TOO_LONG, INVALID_FORMAT]`: `indexOf` gives the position, and the lowest wins → `REQUIRED`. Hibernate keeps violations in a `Set`, so the order inside a pile is not fixed; the winner is the same. The answer has one detail: `body:code`, `REQUIRED`, `A value is required.`
Known bug (NST-28): a word that is not in the list gets `indexOf` = `-1` and beats `REQUIRED`.

**Sample 2: a nested body.** `POST /api/v1/journal-entries`, posting 0 with currency `XYZ`, posting 1 with side `X`:

```
FieldError(field = "postings[0].amount.currency", code = "ValidCurrency", template = "{UNKNOWN_VALUE}")
FieldError(field = "postings[1].side",            code = "ValidEnum",     template = "{NOT_ONE_OF}")
```

Two fields, two piles, two details. A `ValidCurrency` error makes the code `LDG1001`:

```json
"code": "LDG1001",
"details": [
  { "target": "body:postings[0].amount.currency", "violation": "UNKNOWN_VALUE", "message": "The value is not one of the allowed values." },
  { "target": "body:postings[1].side", "violation": "NOT_ONE_OF", "message": "The value must be one of: [C, D]." }
]
```

The order of `details` is not promised (a `Set`, then a `HashMap`).

**Two exceptions, the same job.** Spring chooses per controller method:
- **`MethodArgumentNotValidException`:** the method has only `@Valid @RequestBody` (`createAccount`). Body errors only: `ex.getFieldErrors()`. Handled by `handleMethodArgument`.
- **`HandlerMethodValidationException`:** the method has a check directly on a parameter (`@NotBlank @Size` on the `Idempotency-Key` header). Spring then checks all parameters at once (method validation). `ex.getParameterValidationResults()` holds one box per failed parameter:
  - header: a `ParameterValidationResult`, errors in `getResolvableErrors()`
  - body: a `ParameterErrors` (a child of `ParameterValidationResult`), errors in `getFieldErrors()`, the same `FieldError`s as above
- Handled by `handleMethodValidations`. Check `result instanceof ParameterErrors` **first**: the header code skips every box without `@RequestHeader`, so a body box that reaches it is lost. That is the NST-13 bug: the answer is `400 NOS1000` with `details: []`.

**See it in the debugger:** run the app from IntelliJ with Debug (not in Docker), put a breakpoint on the first line of the handler, send the request, then open `ex` → `validationResult` → `parameterValidationResults` → `0` → `errors`.

Why a check must not crash when another check already refused the value: see "Fail fast vs fail-safe" above.
