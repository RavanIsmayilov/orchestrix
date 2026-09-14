package com.ravan.orchestrix.execution.dto;

import jakarta.validation.constraints.NotBlank;

public record LeaseTokenRequest(
        @NotBlank String leaseToken
) {
}
