# Spring Boot project setup

## What makes a Maven project a Spring Boot project *(2026-10-20)*

IntelliJ's plain Maven wizard gives an empty pom and a "Hello" `main`. A Spring Boot project needs:

1. **Parent** `spring-boot-starter-parent`: manages versions, so dependencies need no `<version>`.
2. **Core starter** `spring-boot-starter`.
3. **Test starter** `spring-boot-starter-test`.
4. **Build plugin** `spring-boot-maven-plugin`: builds the fat jar.
5. The **Maven wrapper** (`mvnw` + `.mvn/wrapper/`).
6. A main class with `@SpringBootApplication` in the right package (`com.nostro.ledger`).

```
@SpringBootApplication =
   scan my classes
 + auto-set-up from the jars
 + manual @Bean recipes
```

Easiest start: generate on start.spring.io and compare its pom with a plain one.

## When must `target/` be in `.gitignore` *(2026-10-20)*

Before the **first build**, not before the folder exists. The first `./mvnw` run fills `target/` with `.class` files and jars that must never be committed. `.mvn/` must stay committed.
