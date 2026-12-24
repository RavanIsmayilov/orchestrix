create table task_attempts (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    task_execution_id uuid not null references task_executions (id),
    attempt integer not null,
    worker_id uuid references workers (id),
    status varchar(20) not null,
    error jsonb,
    started_at timestamptz not null,
    finished_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0,
    constraint uq_task_attempt unique (task_execution_id, attempt)
);
