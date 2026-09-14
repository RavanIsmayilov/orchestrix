package com.ravan.orchestrix.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String status,
        Instant createdAt
) {
}
