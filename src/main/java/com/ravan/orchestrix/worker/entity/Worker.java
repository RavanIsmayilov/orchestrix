package com.ravan.orchestrix.worker.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.ravan.orchestrix.common.entity.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workers")
public class Worker extends TenantScopedEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "queues", columnDefinition = "jsonb", nullable = false)
    private JsonNode queues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "capabilities", columnDefinition = "jsonb")
    private JsonNode capabilities;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private WorkerStatus status = WorkerStatus.OFFLINE;

    @Column(name = "max_concurrency", nullable = false)
    private int maxConcurrency = 1;

    @Column(name = "active_task_count", nullable = false)
    private int activeTaskCount = 0;

    @Column(name = "last_heartbeat_at")
    private Instant lastHeartbeatAt;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public JsonNode getQueues() {
        return queues;
    }

    public void setQueues(JsonNode queues) {
        this.queues = queues;
    }

    public JsonNode getCapabilities() {
        return capabilities;
    }

    public void setCapabilities(JsonNode capabilities) {
        this.capabilities = capabilities;
    }

    public WorkerStatus getStatus() {
        return status;
    }

    public void setStatus(WorkerStatus status) {
        this.status = status;
    }

    public int getMaxConcurrency() {
        return maxConcurrency;
    }

    public void setMaxConcurrency(int maxConcurrency) {
        this.maxConcurrency = maxConcurrency;
    }

    public int getActiveTaskCount() {
        return activeTaskCount;
    }

    public void setActiveTaskCount(int activeTaskCount) {
        this.activeTaskCount = activeTaskCount;
    }

    public Instant getLastHeartbeatAt() {
        return lastHeartbeatAt;
    }

    public void setLastHeartbeatAt(Instant lastHeartbeatAt) {
        this.lastHeartbeatAt = lastHeartbeatAt;
    }

    public boolean hasCapacity() {
        return status == WorkerStatus.ONLINE && activeTaskCount < maxConcurrency;
    }
}
