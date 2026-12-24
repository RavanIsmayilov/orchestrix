package com.ravan.orchestrix.execution.dto;

import java.time.Instant;
import tools.jackson.databind.JsonNode;

public record TaskAttemptResponse(
        int attempt,
        String status,
        String workerName,
        JsonNode error,
        Instant startedAt,
        Instant finishedAt
) {
}
