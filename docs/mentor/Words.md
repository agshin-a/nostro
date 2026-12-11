#flashcards

# Words

> My English word list. Ask Claude with `word: <word>`, and Claude adds it here.
> Review: the Obsidian **Spaced Repetition** plugin (each `::` line is a flashcard), or copy the words into Anki.
> **Use it once:** write each new word in your own sentence in a task note.

## How each word is written

**word** (type) — simple meaning
- *Example:* a sentence from banking or IT
- *Seen in:* where I met it
- *Translation:* (my language)
- *Deutsch:* German term with article — a sentence a German team would say

---

## 2026-10-15 (from the ledger FRD)

**ledger** (noun) — the book where a bank writes down every money movement
- *Example:* "The ledger says the customer has 100 PLN."
- *Seen in:* Ledger-Service-FRD
- *Translation:*
- *Deutsch:* **das Hauptbuch** — „Jede Buchung landet im Hauptbuch.“ (Every posting ends up in the ledger.)

ledger::the book where a bank writes down every money movement

**reversal** (noun) — a new record that cancels an older one, without deleting it
- *Example:* "We fixed the wrong transfer with a reversal."
- *Seen in:* Ledger-Service-FRD, FR-4
- *Translation:*
- *Deutsch:* **die Stornobuchung** (short: **das Storno**) — „Die Überweisung war falsch, wir machen ein Storno.“ (The transfer was wrong, we'll do a reversal.)

reversal::a new record that cancels an older one, without deleting it

**overdraft** (noun) — spending more money than you have in the account
- *Example:* "The ledger rejects the entry because it would cause an overdraft."
- *Seen in:* Ledger-Service-FRD, FR-2
- *Translation:*
- *Deutsch:* **die Überziehung**; the overdraft facility is **der Dispo** — „Das Konto ist im Dispo.“ (The account is in overdraft.)

overdraft::spending more money than you have in the account

**immutable** (adjective) — cannot be changed after it is created
- *Example:* "Journal entries are immutable; we never update them."
- *Seen in:* Ledger-Service-FRD, FR-3
- *Translation:*
- *Deutsch:* **unveränderlich** — „Buchungen sind unveränderlich, wir ändern nichts nachträglich.“ (Postings are immutable; we never change them afterwards.)

immutable::cannot be changed after it is created

**reconcile** (verb) — to compare two records and check that they match
- *Example:* "Every night we reconcile our ledger with the bank statement."
- *Seen in:* Ledger-Service-FRD, FR-11
- *Translation:*
- *Deutsch:* **abstimmen**; the process is **die Abstimmung** — „Die nächtliche Abstimmung mit dem Kontoauszug ist fehlgeschlagen.“ (The nightly reconciliation with the bank statement failed.)

reconcile::to compare two records and check that they match

## 2026-10-19 (from the ledger FRD v1.0)

**grosz / grosze** (noun, Polish) — the small coin of the Polish złoty: 1 PLN = 100 grosze, like cents in a euro
- *Example:* "The ledger stores 30.00 PLN as 3000 grosze, a whole number, so no rounding errors."
- *Seen in:* Ledger-Service-FRD, §0.2 and §2.8 (minor units)
- *Translation:*
- *Deutsch:* **der Cent** (for EUR); the general term is **die Untereinheit** — „Beträge speichern wir in Cent, nicht als Kommazahl.“ (We store amounts in cents, not as decimal numbers.)
- *Note:* Polish plural changes with the number: 1 **grosz**, 2–4 **grosze**, 5+ **groszy**.

grosz::the small coin of the Polish złoty; 1 PLN = 100 grosze, like cents in a euro

## 2026-10-20 (from the Maven build lifecycle guide)

**plugin** (noun) — an add-on tool that gives a program a new skill; the program itself stays the same
- *Example:* "Maven can't build a runnable Spring Boot jar on its own; the `spring-boot-maven-plugin` adds that skill."
- *Seen in:* Maven guide "Introduction to the Build Lifecycle", section Plugins
- *Translation:*
- *Deutsch:* **das Plugin** — „Wir brauchen das Maven-Plugin, sonst ist das Jar nicht lauffähig.“ (We need the Maven plugin, otherwise the jar won't run.)

plugin::an add-on tool that gives a program a new skill; the program itself stays the same

**build** (noun / verb) — the automatic process that turns source code into one file you can run and ship (compile → test → package)
- *Example:* "The build failed because one test failed, so no new jar was made."
- *Seen in:* Maven guide "Introduction to the Build Lifecycle"
- *Translation:*
- *Deutsch:* **der Build** — „Der Build ist rot, bitte keinen Merge, bis die Tests grün sind.“ (The build is red, please don't merge until the tests are green.)

build::the automatic process that turns source code into one file you can run and ship

**scope** (noun) — the range or limits of something: where and when it applies
- *Example:* "The JUnit dependency has `test` scope, so it isn't packed into the production jar." Also: "Overdraft is out of scope for Phase 1."
- *Seen in:* Maven `pom.xml`, `<scope>`
- *Translation:*
- *Deutsch:* **der Umfang** (project scope) / **der Gültigkeitsbereich** (code) — „Overdraft ist nicht im Umfang von Phase 1.“ (Overdraft isn't in the scope of Phase 1.)

scope::the range or limits of something: where and when it applies

**runtime** (noun) — the time while a program is running (opposite: compile time, while it's being built)
- *Example:* "The Postgres driver is needed only at runtime, so it has `runtime` scope."
- *Seen in:* Maven dependency scopes
- *Translation:*
- *Deutsch:* **die Laufzeit** — „Der Fehler tritt erst zur Laufzeit auf, der Build war grün.“ (The error only shows up at runtime; the build was green.)

runtime::the time while a program is running (opposite: compile time)

**BOM, bill of materials** (noun) — a list of all the parts needed to build a product; in Maven, a pom that only lists matching versions of libraries
- *Example:* "We import the Spring Modulith BOM, so all its modules stay on 2.1.0."
- *Seen in:* Maven `<dependencyManagement>`, `spring-boot-dependencies`
- *Translation:*
- *Deutsch:* **die Stückliste** — „Die BOM ist wie eine Stückliste: sie legt fest, welche Version jedes Teils wir verbauen.“ (The BOM is like a parts list: it fixes which version of each part we build in.)

BOM::bill of materials; a list of parts; in Maven, a pom that only lists matching library versions

## 2026-10-25 (from the Docker Compose lesson)

**binaries** (noun, plural) — the compiled, ready-to-run program files (not the source code)
- *Example:* "The Postgres image contains the Postgres binaries, so you don't compile anything."
- *Seen in:* Docker image lesson
- *Translation:*
- *Deutsch:* **die ausführbaren Dateien** — „Im Image liegen nur die fertigen ausführbaren Dateien, kein Quellcode.“ (The image holds only the finished executables, no source code.)

binaries::compiled, ready-to-run program files (not source code)

## 2026-10-25 (from the time types lesson)

**timestamp** (noun) — a stored record of the exact moment something happened
- *Example:* "The `created_at` timestamp says when the account was created."
- *Seen in:* `Account.createdAt`, NFR-5, `Instant` vs `OffsetDateTime`
- *Translation:*
- *Deutsch:* **der Zeitstempel** — „Wir speichern jeden Zeitstempel als `Instant` in UTC.“ (We store every timestamp as an `Instant` in UTC.)

timestamp::a stored record of the exact moment something happened

## 2026-11-05 (from the standard error lesson)

**handler** (noun) — a method or class that deals with one situation when it happens
- *Example:* "The error handler turns a broken JSON body into our standard error."
- *Seen in:* LED-006, `@ExceptionHandler`, `@RestControllerAdvice`
- *Translation:*
- *Deutsch:* **der Handler / die Behandlung** — „Der Handler fängt die Exception ab und baut die Fehlerantwort.“ (The handler catches the exception and builds the error answer.)

handler::a method that deals with one situation when it happens
