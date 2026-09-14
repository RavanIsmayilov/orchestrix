package com.ravan.orchestrix.definition.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

public record TaskDefinitionDto(
        @NotBlank String taskKey,
        @NotBlank String taskType,
        List<String> dependsOn,
        @NotBlank String queue,
        Map<String, Object> inputMapping,
        Map<String, Object> outputMapping,
        Long timeoutSeconds,
        RetryPolicyDto retryPolicy,
        String condition,
        String compensationTaskKey,
        Integer priority
) {
    public List<String> dependsOnOrEmpty() {
        return dependsOn == null ? List.of() : dependsOn;
    }

    public int priorityOrDefault() {
        return priority == null ? 0 : priority;
    }
}
