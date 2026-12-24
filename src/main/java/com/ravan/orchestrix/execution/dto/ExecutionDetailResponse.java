package com.ravan.orchestrix.execution.dto;

import java.time.Instant;
import java.util.List;
import tools.jackson.databind.JsonNode;

public record ExecutionDetailResponse(
        ExecutionSummaryResponse summary,
        JsonNode input,
        JsonNode output,
        String error,
        Instant deadlineAt,
        JsonNode graph,
        List<TaskRunResponse> tasks
) {
}
