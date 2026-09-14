package com.ravan.orchestrix.definition.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record GraphDefinitionDto(
        @NotEmpty List<TaskDefinitionDto> tasks
) {
}
