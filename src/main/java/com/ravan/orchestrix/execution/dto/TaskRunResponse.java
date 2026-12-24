package com.ravan.orchestrix.execution.dto;

import java.util.List;

public record TaskRunResponse(
        TaskExecutionResponse task,
        List<TaskAttemptResponse> attempts
) {
}
