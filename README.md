# Orchestrix

A distributed workflow and background-job orchestration engine, built as a modular monolith on Spring Boot. Workflows are defined as versioned, immutable DAGs; executions are driven by a persistent state machine with worker leasing, retries with backoff, dead-letter handling, saga-style compensation, and a transactional outbox for event delivery.

## Stack

Java 21, Spring Boot 3.4, Spring Security (JWT + API keys), Spring Data JPA, PostgreSQL 16, Flyway, Redis, RabbitMQ, MapStruct, springdoc-openapi.

## Core concepts

- **Multi-tenant** — shared schema, every tenant-scoped table carries `tenant_id`, all queries filter by it explicitly; role-based access (OWNER/ADMIN/DEVELOPER/OPERATOR/VIEWER) enforced with `@PreAuthorize`.
- **Workflow definitions** — draft/publish lifecycle, DAG validation (cycle detection, topological sort), immutable published versions.
- **Condition DSL** — a small closed grammar for task branching (comparisons, AND/OR/NOT, dotted-path lookups) — no scripting engine, no arbitrary code execution.
- **Execution engine** — explicit state machines for workflows and tasks, dependency resolution, fan-out/fan-in, concurrency limits, idempotent execution creation via a request-hash + unique constraint.
- **Worker protocol** — REST-based register/heartbeat/claim/lease/complete/fail, `SELECT ... FOR UPDATE SKIP LOCKED` claiming, cryptographically random lease tokens, automatic lease recovery.
- **Retry & dead-letter** — exponential backoff with jitter, persisted retry scheduling (survives restarts), manual retry/skip from dead-letter with audit trail.
- **Compensation** — reverse-order saga compensation for completed tasks that declare a compensation task, tracked separately from original attempt history.
- **Outbox & events** — domain events written to an outbox table in the same transaction as the state change, relayed to RabbitMQ with publisher confirms and an idempotent consumer.
- **Scheduler** — cron and one-time schedules, timezone-aware, misfire policies (SKIP/FIRE_ONCE/CATCH_UP_LIMITED), cross-instance lock via ShedLock so only one instance fires a given tick.

## Setup

1. Copy `.env.example` to `.env` and adjust values for your environment.
2. Start PostgreSQL 16, Redis, and RabbitMQ.
3. Create a database and role matching `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`.
4. Export the `.env` variables into your shell.

## Run

```
mvn spring-boot:run
```

Flyway migrations run automatically on startup. API docs at `/swagger-ui.html`.
