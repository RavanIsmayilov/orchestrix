package com.ravan.orchestrix.tenant.dto;

import java.time.Instant;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String name,
        String slug,
        String timezone,
        String status,
        Instant createdAt
) {
}
