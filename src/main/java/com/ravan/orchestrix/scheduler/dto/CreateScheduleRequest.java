package com.ravan.orchestrix.scheduler.dto;

import com.ravan.orchestrix.scheduler.entity.MisfirePolicy;
import com.ravan.orchestrix.scheduler.entity.ScheduleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record CreateScheduleRequest(
        @NotNull UUID workflowDefinitionId,
        @NotBlank String name,
        @NotNull ScheduleType scheduleType,
        String cronExpression,
        Instant oneTimeAt,
        String timezone,
        MisfirePolicy misfirePolicy,
        Integer catchUpLimit,
        Map<String, Object> input
) {
}
