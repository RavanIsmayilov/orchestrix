package com.ravan.orchestrix.definition.dag;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.definition.dto.TaskDefinitionDto;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class GraphAccessor {

    private final ObjectMapper objectMapper;

    public GraphAccessor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GraphDefinitionDto parse(JsonNode graphDefinition) {
        return objectMapper.convertValue(graphDefinition, GraphDefinitionDto.class);
    }

    public Map<String, TaskDefinitionDto> byKey(GraphDefinitionDto graph) {
        return graph.tasks().stream().collect(Collectors.toMap(TaskDefinitionDto::taskKey, t -> t));
    }
}
