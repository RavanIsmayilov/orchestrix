package com.ravan.orchestrix.worker.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record CreateApiKeyRequest(
        @NotBlank String name,
        Instant expiresAt
) {
}
