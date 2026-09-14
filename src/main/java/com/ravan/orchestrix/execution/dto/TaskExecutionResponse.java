package com.ravan.orchestrix.execution.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record TaskExecutionResponse(
        UUID id,
        UUID workflowExecutionId,
        String taskKey,
        String taskType,
        String status,
        int attempt,
        int priority,
        JsonNode input,
        JsonNode output,
        JsonNode error,
        boolean compensation,
        Instant availableAt,
        Instant startedAt,
        Instant completedAt
) {
}
