package com.ravan.orchestrix.worker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

public record RegisterWorkerRequest(
        @NotBlank String name,
        @NotEmpty List<String> queues,
        Map<String, Object> capabilities,
        @Positive int maxConcurrency
) {
}
