package com.ravan.orchestrix.execution.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record ClaimedTaskResponse(
        UUID taskExecutionId,
        UUID workflowExecutionId,
        String taskKey,
        String taskType,
        JsonNode input,
        int attempt,
        String leaseToken,
        Instant leaseExpiresAt
) {
}
