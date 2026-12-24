package com.ravan.orchestrix.execution.entity;

import com.ravan.orchestrix.common.entity.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "task_attempts")
public class TaskAttempt extends TenantScopedEntity {

    @Column(name = "task_execution_id", nullable = false, updatable = false)
    private UUID taskExecutionId;

    @Column(name = "attempt", nullable = false, updatable = false)
    private int attempt;

    @Column(name = "worker_id", updatable = false)
    private UUID workerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TaskAttemptStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "error", columnDefinition = "jsonb")
    private JsonNode error;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected TaskAttempt() {
    }

    public static TaskAttempt start(TaskExecution task, UUID workerId) {
        TaskAttempt attempt = new TaskAttempt();
        attempt.setTenantId(task.getTenantId());
        attempt.taskExecutionId = task.getId();
        attempt.attempt = task.getAttempt();
        attempt.workerId = workerId;
        attempt.status = TaskAttemptStatus.RUNNING;
        attempt.startedAt = Instant.now();
        return attempt;
    }

    public void finish(TaskAttemptStatus outcome, JsonNode failure) {
        status = outcome;
        error = failure;
        finishedAt = Instant.now();
    }

    public UUID getTaskExecutionId() {
        return taskExecutionId;
    }

    public int getAttempt() {
        return attempt;
    }

    public UUID getWorkerId() {
        return workerId;
    }

    public TaskAttemptStatus getStatus() {
        return status;
    }

    public JsonNode getError() {
        return error;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
