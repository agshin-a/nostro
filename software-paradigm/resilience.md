# Resilience

## Jitter *(2026-10-18)*

A random spread added to retry delays.

```
without jitter:  1,000 clients fail at 12:00:00 -> all retry at 12:00:01 -> service down again (retry storm)
with jitter:     retries spread over 12:00:01 .. 12:00:05 -> service can recover
```

It comes back when `account-service` calls `ledger-service` with Resilience4j retries.
