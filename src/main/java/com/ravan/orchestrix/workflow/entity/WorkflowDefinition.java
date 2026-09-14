package com.ravan.orchestrix.workflow.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.ravan.orchestrix.common.entity.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workflow_definitions", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "key"}))
public class WorkflowDefinition extends TenantScopedEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "key", nullable = false)
    private String key;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private WorkflowStatus status = WorkflowStatus.DRAFT;

    @Column(name = "current_version")
    private Integer currentVersion;

    @Column(name = "concurrency_limit")
    private Integer concurrencyLimit;

    @Column(name = "default_timeout_seconds", nullable = false)
    private long defaultTimeoutSeconds = 3600;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "draft_graph", columnDefinition = "jsonb")
    private JsonNode draftGraph;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "draft_input_schema", columnDefinition = "jsonb")
    private JsonNode draftInputSchema;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public WorkflowStatus getStatus() {
        return status;
    }

    public void setStatus(WorkflowStatus status) {
        this.status = status;
    }

    public Integer getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(Integer currentVersion) {
        this.currentVersion = currentVersion;
    }

    public Integer getConcurrencyLimit() {
        return concurrencyLimit;
    }

    public void setConcurrencyLimit(Integer concurrencyLimit) {
        this.concurrencyLimit = concurrencyLimit;
    }

    public long getDefaultTimeoutSeconds() {
        return defaultTimeoutSeconds;
    }

    public void setDefaultTimeoutSeconds(long defaultTimeoutSeconds) {
        this.defaultTimeoutSeconds = defaultTimeoutSeconds;
    }

    public JsonNode getDraftGraph() {
        return draftGraph;
    }

    public void setDraftGraph(JsonNode draftGraph) {
        this.draftGraph = draftGraph;
    }

    public JsonNode getDraftInputSchema() {
        return draftInputSchema;
    }

    public void setDraftInputSchema(JsonNode draftInputSchema) {
        this.draftInputSchema = draftInputSchema;
    }
}
