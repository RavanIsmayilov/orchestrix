package com.ravan.orchestrix.execution.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record ClaimTasksRequest(
        @NotEmpty List<String> queues,
        @Positive int maxTasks
) {
}
