package com.ravan.orchestrix.definition.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record WorkflowVersionResponse(
        UUID id,
        UUID workflowDefinitionId,
        int versionNumber,
        JsonNode graphDefinition,
        JsonNode inputSchema,
        UUID createdBy,
        Instant createdAt
) {
}
