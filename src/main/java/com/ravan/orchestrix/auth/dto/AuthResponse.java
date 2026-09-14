package com.ravan.orchestrix.auth.dto;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        UUID userId,
        UUID tenantId,
        String role
) {
}
