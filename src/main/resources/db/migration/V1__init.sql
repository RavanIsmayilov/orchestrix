create table users (
    id uuid primary key,
    email varchar(320) not null,
    password_hash varchar(255) not null,
    full_name varchar(200) not null,
    status varchar(20) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0
);
create unique index uq_users_email on users (lower(email));

create table tenants (
    id uuid primary key,
    name varchar(200) not null,
    slug varchar(80) not null,
    timezone varchar(64) not null default 'UTC',
    status varchar(20) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0
);
create unique index uq_tenants_slug on tenants (slug);

create table memberships (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    user_id uuid not null references users (id),
    role varchar(20) not null check (role in ('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')),
    status varchar(20) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0,
    constraint uq_membership_tenant_user unique (tenant_id, user_id)
);
create index idx_memberships_user on memberships (user_id);
create index idx_memberships_tenant on memberships (tenant_id, status);

create table refresh_tokens (
    id uuid primary key,
    user_id uuid not null references users (id),
    tenant_id uuid not null references tenants (id),
    token_hash varchar(64) not null,
    family_id uuid not null,
    issued_at timestamptz not null,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    replaced_by_token_id uuid
);
create unique index uq_refresh_tokens_hash on refresh_tokens (token_hash);
create index idx_refresh_tokens_family on refresh_tokens (family_id);

create table workers (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    name varchar(200) not null,
    queues jsonb not null,
    capabilities jsonb,
    status varchar(20) not null,
    max_concurrency integer not null default 1,
    active_task_count integer not null default 0,
    last_heartbeat_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0
);
create index idx_workers_tenant on workers (tenant_id);

create table worker_api_keys (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    worker_id uuid not null references workers (id),
    name varchar(200) not null,
    key_prefix varchar(20) not null,
    key_hash varchar(64) not null,
    expires_at timestamptz,
    revoked_at timestamptz,
    last_used_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0
);
create unique index uq_worker_api_keys_hash on worker_api_keys (key_hash);
create index idx_worker_api_keys_worker on worker_api_keys (worker_id);

create table audit_records (
    id uuid primary key,
    tenant_id uuid not null,
    actor_user_id uuid,
    actor_type varchar(20) not null,
    action varchar(100) not null,
    entity_type varchar(100) not null,
    entity_id uuid,
    metadata jsonb,
    correlation_id varchar(100),
    created_at timestamptz not null default now()
);
create index idx_audit_tenant_created on audit_records (tenant_id, created_at desc);
create index idx_audit_entity on audit_records (tenant_id, entity_type, entity_id);

create table workflow_definitions (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    name varchar(200) not null,
    key varchar(128) not null,
    description text,
    status varchar(20) not null,
    current_version integer,
    concurrency_limit integer,
    default_timeout_seconds bigint not null default 3600,
    draft_graph jsonb,
    draft_input_schema jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0,
    constraint uq_workflow_tenant_key unique (tenant_id, key)
);
create index idx_workflow_definitions_tenant on workflow_definitions (tenant_id);

create table workflow_versions (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    workflow_definition_id uuid not null references workflow_definitions (id),
    version_number integer not null,
    graph_definition jsonb not null,
    input_schema jsonb,
    created_by uuid,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0,
    constraint uq_workflow_version_number unique (workflow_definition_id, version_number)
);
create index idx_workflow_versions_def on workflow_versions (workflow_definition_id);

create table workflow_executions (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    workflow_definition_id uuid not null references workflow_definitions (id),
    workflow_version_id uuid not null references workflow_versions (id),
    idempotency_key varchar(255) not null,
    request_hash varchar(64) not null,
    status varchar(20) not null,
    input jsonb,
    output jsonb,
    error text,
    correlation_id varchar(100),
    started_at timestamptz,
    completed_at timestamptz,
    deadline_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0,
    constraint uq_execution_idempotency unique (tenant_id, workflow_definition_id, idempotency_key)
);
create index idx_executions_tenant_status on workflow_executions (tenant_id, status);
create index idx_executions_tenant_workflow on workflow_executions (tenant_id, workflow_definition_id);
create index idx_executions_deadline on workflow_executions (status, deadline_at) where status = 'RUNNING';

create table task_executions (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    workflow_execution_id uuid not null references workflow_executions (id),
    task_key varchar(200) not null,
    task_type varchar(100) not null,
    queue_name varchar(100) not null,
    status varchar(20) not null,
    attempt integer not null default 0,
    priority integer not null default 0,
    available_at timestamptz,
    lease_owner uuid,
    lease_token varchar(64),
    lease_expires_at timestamptz,
    heartbeat_at timestamptz,
    input jsonb,
    output jsonb,
    error jsonb,
    last_completion_id varchar(255),
    timeout_seconds bigint,
    started_at timestamptz,
    completed_at timestamptz,
    is_compensation boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0,
    constraint uq_task_execution_key unique (workflow_execution_id, task_key)
);
create index idx_task_executions_execution on task_executions (workflow_execution_id);
create index idx_task_executions_tenant_status on task_executions (tenant_id, status);
create index idx_task_executions_ready on task_executions (tenant_id, queue_name, priority desc, available_at)
    where status = 'READY';
create index idx_task_executions_lease_expiry on task_executions (lease_expires_at) where status in ('LEASED','RUNNING');
create index idx_task_executions_retry_due on task_executions (available_at) where status = 'RETRY_WAIT';

create table schedules (
    id uuid primary key,
    tenant_id uuid not null references tenants (id),
    workflow_definition_id uuid not null references workflow_definitions (id),
    name varchar(200) not null,
    schedule_type varchar(20) not null,
    cron_expression varchar(120),
    one_time_at timestamptz,
    timezone varchar(64) not null default 'UTC',
    misfire_policy varchar(20) not null default 'SKIP',
    status varchar(20) not null,
    input jsonb,
    next_fire_at timestamptz,
    last_fired_at timestamptz,
    catch_up_limit integer,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    version bigint not null default 0
);
create index idx_schedules_tenant on schedules (tenant_id);
create index idx_schedules_due on schedules (next_fire_at) where status = 'ACTIVE';

create table schedule_occurrences (
    id uuid primary key,
    schedule_id uuid not null references schedules (id),
    fire_time timestamptz not null,
    workflow_execution_id uuid,
    created_at timestamptz not null default now(),
    constraint uq_schedule_occurrence unique (schedule_id, fire_time)
);

create table outbox_events (
    id uuid primary key,
    tenant_id uuid not null,
    aggregate_id uuid not null,
    event_type varchar(100) not null,
    schema_version integer not null default 1,
    correlation_id varchar(100),
    causation_id varchar(100),
    payload jsonb not null,
    occurred_at timestamptz not null,
    status varchar(20) not null default 'PENDING',
    attempts integer not null default 0,
    published_at timestamptz,
    last_error text
);
create index idx_outbox_status_occurred on outbox_events (status, occurred_at);

create table processed_events (
    event_id uuid primary key,
    consumer_name varchar(100) not null,
    processed_at timestamptz not null
);

create table shedlock (
    name varchar(64) not null primary key,
    lock_until timestamp(3) not null,
    locked_at timestamp(3) not null,
    locked_by varchar(255) not null
);
