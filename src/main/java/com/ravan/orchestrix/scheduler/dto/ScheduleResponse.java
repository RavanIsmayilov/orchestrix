package com.ravan.orchestrix.scheduler.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record ScheduleResponse(
        UUID id,
        UUID tenantId,
        UUID workflowDefinitionId,
        String name,
        String scheduleType,
        String cronExpression,
        Instant oneTimeAt,
        String timezone,
        String misfirePolicy,
        String status,
        JsonNode input,
        Instant nextFireAt,
        Instant lastFiredAt
) {
}
