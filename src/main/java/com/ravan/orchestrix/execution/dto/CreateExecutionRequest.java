package com.ravan.orchestrix.execution.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record CreateExecutionRequest(
        JsonNode input
) {
}
