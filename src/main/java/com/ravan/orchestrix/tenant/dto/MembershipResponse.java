package com.ravan.orchestrix.tenant.dto;

import java.time.Instant;
import java.util.UUID;

public record MembershipResponse(
        UUID id,
        UUID tenantId,
        UUID userId,
        String userEmail,
        String role,
        String status,
        Instant createdAt
) {
}
