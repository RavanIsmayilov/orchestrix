package com.ravan.orchestrix.workflow.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record WorkflowResponse(
        UUID id,
        UUID tenantId,
        String name,
        String key,
        String description,
        String status,
        Integer currentVersion,
        Integer concurrencyLimit,
        long defaultTimeoutSeconds,
        JsonNode draftGraph,
        JsonNode draftInputSchema,
        Instant createdAt,
        Instant updatedAt
) {
}
