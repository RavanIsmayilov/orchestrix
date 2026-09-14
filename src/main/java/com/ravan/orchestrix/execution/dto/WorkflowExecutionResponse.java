package com.ravan.orchestrix.execution.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record WorkflowExecutionResponse(
        UUID id,
        UUID tenantId,
        UUID workflowDefinitionId,
        UUID workflowVersionId,
        String idempotencyKey,
        String status,
        JsonNode input,
        JsonNode output,
        String error,
        Instant startedAt,
        Instant completedAt,
        Instant deadlineAt,
        Instant createdAt
) {
}
