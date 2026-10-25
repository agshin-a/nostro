# Maven

## 1. Build *(2026-10-20)*

A **build** turns source code (`.java` text) into one runnable file, the **artifact** (for us a `.jar`).

```
src/main/java/*.java --> [ Maven ] --> target/ledger-service-1.0-SNAPSHOT.jar
```

- Same result everywhere (Mac, CI, server) from the same `pom.xml`.
- Tests are a gate: a failed test means no new jar.
- One file to deploy: Docker later just copies the jar.

## 2. The Maven wrapper `mvnw` *(2026-10-25)*

`mvnw` is a **file** (a shell script), not a folder. It runs Maven and downloads the pinned version first if missing, so nobody has to install Maven and everyone gets the same version.

```
ledger-service/
  mvnw            script for Mac/Linux (you run: ./mvnw ...)
  mvnw.cmd        same for Windows
  .mvn/wrapper/   settings: "use Maven 3.9.16"  (commit it to git!)
  pom.xml
  src/
```

- `./` = "run the file in this folder", so run it inside `ledger-service/`.
- Maven itself is downloaded once into `~/.m2/`.
- If Maven is installed, `mvn package` does the same; the wrapper only guarantees the version.

## 3. Lifecycle, phases and goals *(2026-10-20)*

```
validate -> compile -> test -> package -> verify -> install
```

- Asking for a phase also runs **all phases before it**. `./mvnw package` =
  1. **validate**: pom is correct
  2. **compile**: `.java` → `.class` in `target/classes/`
  3. **test**: runs tests (we have none yet)
  4. **package**: makes the jar (here the fat jar)
- A phase does nothing alone. **Goals** (one job of a plugin, `plugin:goal`, e.g. `compiler:compile`) are bound to phases and do the work.
- `<packaging>jar</packaging>` binds the defaults: `compiler:compile` → compile, `surefire:test` → test, `jar:jar` → package.
- Listing a plugin in the pom is not enough; it needs the goal to run (`<executions>`), unless a parent already declares it.

Source: Maven guide "Introduction to the Build Lifecycle".

## 4. Plugins *(2026-10-20)*

An add-on that gives Maven a skill. Maven alone only knows the order of steps.

| Plugin | Job |
|---|---|
| Compiler | `.java` → `.class` |
| Surefire | runs tests |
| Jar | thin jar |
| `spring-boot-maven-plugin` | repackages into the runnable fat jar |

`ledger-service` writes **only** `spring-boot-maven-plugin` in the pom; the others are bound by `jar` packaging and configured by `spring-boot-starter-parent`.

Added later, when a task needs them: Failsafe (integration tests, T14), JaCoCo (coverage, D06), Jib or `spring-boot:build-image` (image without a Dockerfile, D09).

## 5. Thin jar vs fat jar *(2026-10-20)*

| | Thin | Fat |
|---|---|---|
| Made by | `jar:jar` | `spring-boot:repackage` (after `jar:jar`) |
| Contains | only my classes | my classes + all dependency jars in `BOOT-INF/lib/` + a launcher |
| Size (empty project) | ~5 KB | ~20 MB |
| `java -jar` | fails (Spring missing) | runs anywhere with Java 25 |

With `spring-boot-starter-parent` no `<executions>` is needed. Check: `./mvnw help:effective-pom`, search `repackage`.

## 6. Classpath *(2026-10-20)*

The **list of places (folders and jars) where Java looks for classes**. Not found → compile error `cannot find symbol`, or at run time `ClassNotFoundException` / `NoClassDefFoundError`.

| Classpath | Used by | Contains |
|---|---|---|
| compile | compiler for `src/main` | `target/classes` + `compile` and `provided` jars |
| test | compiler + Surefire for `src/test` | above + `target/test-classes` + `runtime` and `test` jars |
| runtime | the running app | `target/classes` + `compile` and `runtime` jars |

The fat jar **is** the runtime classpath packed in one file (`BOOT-INF/classes/` = my code, `BOOT-INF/lib/*.jar` = libraries). Jars live in `~/.m2/repository/`. See it: `./mvnw dependency:build-classpath`.

## 7. Runtime jars *(2026-10-20)*

Libraries with `<scope>runtime</scope>`: needed when the app runs, never when my code compiles.

- My code uses only interfaces (`java.sql.Connection`, `DataSource`).
- The Postgres driver is the implementation, found at run time.
- `runtime` scope keeps it off the compile classpath, so nobody imports `org.postgresql...` by mistake. Another database = change one dependency.

## 8. Dependency scope *(2026-10-20)*

| Scope | Compile `src/main` | Tests | Runtime / fat jar | Example |
|---|---|---|---|---|
| `compile` (default) | yes | yes | yes | `spring-boot-starter` |
| `test` | no | yes | no | `spring-boot-starter-test` |
| `runtime` | no | yes | yes | Postgres JDBC driver |
| `provided` | yes | yes | no | Servlet API on an external Tomcat (rare) |
| `system` | yes | yes | yes | none; deprecated, breaks on other machines |
| `import` | only in `<dependencyManagement>`, type `pom` | | | copies a BOM's version list |

Scope does two jobs: which classpaths get the library, and whether it is passed on (transitivity). B gets the **narrower** of the two scopes; A's own `provided`/`test` dependencies are never passed on. Rule: pick the narrowest scope that works.

Source: Maven guide "Introduction to the Dependency Mechanism".

## 9. Transitive dependencies *(2026-10-20)*

"The dependencies of my dependencies." One line (`spring-boot-starter`) brings about 15 libraries. See them: `./mvnw dependency:tree`.

```
my pom -> spring-boot-starter -> spring-core, logback, snakeyaml, ...
                                  (and theirs, with no level limit)
```

| Tool | Who | What |
|---|---|---|
| Mediation | Maven | two versions of one library → the **nearest** wins; equal depth → first declared |
| Dependency management | my pom / parent | fixes versions centrally |
| Scope | my pom | `test` things never reach the production jar |
| Exclusion | me | "bring Y but not its Z" |
| Optional | library author | "my Z is not passed on" |

Good practice: if my code `import`s a class directly, declare its library in my pom.

## 10. `<dependencyManagement>` and the BOM *(2026-10-20)*

A **price list, not a shopping cart**: sets versions, adds nothing.

| Section | Adds the library? | Sets version? |
|---|---|---|
| `<dependencies>` | yes | only if I write `<version>` |
| `<dependencyManagement>` | no | yes |

```
ledger-service -> spring-boot-starter-parent 4.1.1 -> spring-boot-dependencies 4.1.1 (BOM, ~650 entries)
```

e.g. `postgresql` → 42.7.13. Override with a property (`<postgresql.version>`) only with a reason such as a security fix.

My own `<dependencyManagement>` only when: (1) a library family ships its own BOM (Spring Modulith, Spring Cloud); (2) I must force a transitive version (CVE); (3) I have several modules of my own.

**Why a BOM:** Modulith modules mixed at 2.0.1 and 2.1.0 → **build green** but `NoSuchMethodError` at startup. Green build + `NoSuchMethodError` almost always means mixed versions → `mvn dependency:tree`.
