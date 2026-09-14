package com.ravan.orchestrix.worker.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record WorkerResponse(
        UUID id,
        UUID tenantId,
        String name,
        JsonNode queues,
        JsonNode capabilities,
        String status,
        int maxConcurrency,
        int activeTaskCount,
        Instant lastHeartbeatAt
) {
}
