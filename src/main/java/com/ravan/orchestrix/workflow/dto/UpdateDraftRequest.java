package com.ravan.orchestrix.workflow.dto;

import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record UpdateDraftRequest(
        String name,
        String description,
        Integer concurrencyLimit,
        Long defaultTimeoutSeconds,
        @Valid @NotNull GraphDefinitionDto graph,
        Map<String, Object> inputSchema
) {
}
