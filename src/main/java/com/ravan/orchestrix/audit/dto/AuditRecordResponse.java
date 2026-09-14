package com.ravan.orchestrix.audit.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record AuditRecordResponse(
        UUID id,
        UUID tenantId,
        UUID actorUserId,
        String actorType,
        String action,
        String entityType,
        UUID entityId,
        JsonNode metadata,
        String correlationId,
        Instant createdAt
) {
}
