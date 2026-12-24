package com.ravan.orchestrix.execution.dto;

import java.time.Instant;
import java.util.UUID;

public record ExecutionSummaryResponse(
        UUID id,
        UUID workflowId,
        String workflowName,
        int versionNumber,
        String status,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt
) {
}
