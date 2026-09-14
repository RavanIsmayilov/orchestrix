package com.ravan.orchestrix.workflow.dto;

import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Map;

public record CreateWorkflowRequest(
        @NotBlank String name,
        @NotBlank @Pattern(regexp = "^[a-z0-9][a-z0-9_-]{1,126}[a-z0-9]$") String key,
        String description,
        Integer concurrencyLimit,
        Long defaultTimeoutSeconds,
        @Valid GraphDefinitionDto graph,
        Map<String, Object> inputSchema
) {
}
