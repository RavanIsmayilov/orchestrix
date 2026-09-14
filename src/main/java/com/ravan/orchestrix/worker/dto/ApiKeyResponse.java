package com.ravan.orchestrix.worker.dto;

import java.time.Instant;
import java.util.UUID;

public record ApiKeyResponse(
        UUID id,
        String name,
        String keyPrefix,
        String rawKey,
        Instant expiresAt,
        Instant createdAt
) {
}
