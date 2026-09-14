package com.ravan.orchestrix.execution.dto;

import jakarta.validation.constraints.NotBlank;

public record FailTaskRequest(
        @NotBlank String leaseToken,
        @NotBlank String completionId,
        String errorCode,
        String errorMessage
) {
}
