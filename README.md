# Nostro

Nostro is a neobank backend: customer onboarding, accounts, a double-entry ledger and SEPA payments.
It is a solo learning project, built step by step to learn fintech system design and modern Java.

## Tech stack

| Component | Version |
|---|---|
| Java | 25 LTS (Eclipse Temurin) |
| Spring Boot | 4.1.x |
| Build | Maven 3.9.x, through the Maven Wrapper |

## Architecture

A modular monolith built with Spring Modulith (`customer`, `accounts`, `ledger`, `payments`, `history`),
plus two separate services added later: the Ledger and a Payments Orchestrator.

## How to build

Coming soon: the application code starts with the project skeleton.

## Status

Early stage: repository setup and domain study.
