package com.ravan.orchestrix.deadletter.dto;

import com.ravan.orchestrix.execution.dto.ExecutionSummaryResponse;
import com.ravan.orchestrix.execution.dto.TaskExecutionResponse;

public record DeadLetterResponse(
        TaskExecutionResponse task,
        ExecutionSummaryResponse execution
) {
}
