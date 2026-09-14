package com.ravan.orchestrix.execution.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;

public record CompleteTaskRequest(
        @NotBlank String leaseToken,
        @NotBlank String completionId,
        JsonNode output
) {
}
