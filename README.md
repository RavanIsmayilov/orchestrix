# Orchestrix

A distributed workflow and background-job orchestration engine, built as a modular monolith on Spring Boot. Workflows are defined as versioned, immutable DAGs; executions are driven by a persistent state machine with worker leasing, retries with backoff, dead-letter handling, saga-style compensation, and a transactional outbox for event delivery.

[Live demo](https://orchestrix-eight.vercel.app): the frontend with sample data. It simulates the backend in the browser, so nothing is sent to a server.

![An execution with a failed task: its place in the workflow, the timeline and every attempt](docs/images/execution.png)

## Stack

Backend: Java 21, Spring Boot 4.2, Spring Security (JWT + API keys), Spring Data JPA, PostgreSQL 16, Flyway, Redis, RabbitMQ, MapStruct, springdoc-openapi.

Frontend: React 19, TypeScript 7, Vite 8, Tailwind CSS 4, Base UI, React Flow, TanStack Query and Router, React Hook Form, Zod. Tested with Vitest and Playwright.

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

## Run locally

Needs Java 21, Maven, Node.js 24 and Docker.

```bash
docker compose up --wait      # PostgreSQL, Redis and RabbitMQ
npm --prefix frontend ci
npm --prefix frontend run build
mvn spring-boot:run
python3 scripts/demo.py       # creates a shop with workers, and prints how to sign in
```

Open <http://localhost:8080>. One courier task in the demo fails often, so there is always something to retry or skip.

The defaults fit `compose.yaml`. `.env.example` lists all settings. Flyway migrations run on startup. The API docs are at <http://localhost:8080/swagger-ui.html>; health and Prometheus metrics are on port 8081 under `/actuator`.

`mvn test` needs the same three services. `scripts/smoke.py` runs one workflow through the API.

## Frontend

![The editor of a workflow draws the tasks while you change the definition](docs/images/workflow.png)

| Page | What you do there |
| --- | --- |
| Executions | Follow a run on the graph and the timeline, see each attempt, retry or skip a task, cancel |
| Workflows | Change the definition, save a draft, publish a version, start it |
| Schedules | Start a workflow by cron, pause and resume |
| Workers | Add a worker and get its key, see its load, stop new tasks |
| Dead letter | Retry or skip the tasks that used all their attempts |

The code is in `frontend/src`: `routes` holds the pages, `features` one folder per subject, and `shared` the parts that every feature uses. Spring Boot serves the build, so one image holds the whole application.

```bash
cd frontend
npm run dev      # http://localhost:5173, sends /api to port 8080
npm run check    # lint and format
npm test
npm run e2e      # needs npm run build; starts the backend when it is not running
```

`npm run build:demo` builds the live demo, in which `src/demo` takes the place of the backend.

## Kubernetes

Argo CD deploys the [Helm chart](deploy/chart) to a test and a production environment:

```bash
scripts/lab.sh up        # k3d cluster with Argo CD and the test environment
scripts/lab.sh release   # production, which a person always starts
```

The [Kubernetes guide](docs/kubernetes.md) covers releases, rollback, scaling and what to do when a pod fails. CI runs all of it on every push, including a rollout under load and five broken deployments.
