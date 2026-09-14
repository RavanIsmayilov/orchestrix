package com.ravan.orchestrix.definition.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.ravan.orchestrix.common.entity.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workflow_versions", uniqueConstraints =
        @UniqueConstraint(columnNames = {"workflow_definition_id", "version_number"}))
public class WorkflowVersion extends TenantScopedEntity {

    @Column(name = "workflow_definition_id", nullable = false, updatable = false)
    private UUID workflowDefinitionId;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "graph_definition", columnDefinition = "jsonb", nullable = false, updatable = false)
    private JsonNode graphDefinition;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_schema", columnDefinition = "jsonb", updatable = false)
    private JsonNode inputSchema;

    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    public UUID getWorkflowDefinitionId() {
        return workflowDefinitionId;
    }

    public void setWorkflowDefinitionId(UUID workflowDefinitionId) {
        this.workflowDefinitionId = workflowDefinitionId;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(int versionNumber) {
        this.versionNumber = versionNumber;
    }

    public JsonNode getGraphDefinition() {
        return graphDefinition;
    }

    public void setGraphDefinition(JsonNode graphDefinition) {
        this.graphDefinition = graphDefinition;
    }

    public JsonNode getInputSchema() {
        return inputSchema;
    }

    public void setInputSchema(JsonNode inputSchema) {
        this.inputSchema = inputSchema;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }
}
