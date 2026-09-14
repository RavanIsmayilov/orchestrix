package com.ravan.orchestrix.definition.dto;

import java.util.List;

public record RetryPolicyDto(
        int maxAttempts,
        long initialDelaySeconds,
        double multiplier,
        long maximumDelaySeconds,
        double jitterFactor,
        List<String> retryableErrorCodes
) {
    public static RetryPolicyDto defaultPolicy() {
        return new RetryPolicyDto(3, 5, 2.0, 300, 0.2, List.of());
    }
}
