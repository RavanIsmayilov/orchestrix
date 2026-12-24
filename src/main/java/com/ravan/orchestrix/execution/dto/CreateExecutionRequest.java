package com.ravan.orchestrix.execution.dto;

import tools.jackson.databind.JsonNode;

public record CreateExecutionRequest(
        JsonNode input
) {
}
