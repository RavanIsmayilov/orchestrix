package com.ravan.orchestrix.execution.dto;

public record OperationalSummaryResponse(
        long queuedExecutions,
        long runningExecutions,
        long succeededExecutions,
        long failedExecutions,
        long readyTasks,
        long deadLetteredTasks,
        long retryWaitTasks,
        long onlineWorkers,
        long outboxBacklog
) {
}
