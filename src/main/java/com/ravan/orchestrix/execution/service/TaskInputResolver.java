package com.ravan.orchestrix.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TaskInputResolver {

    private final ObjectMapper objectMapper;

    public TaskInputResolver(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode resolve(Map<String, Object> inputMapping, JsonNode context) {
        ObjectNode result = objectMapper.createObjectNode();
        if (inputMapping == null) {
            return result;
        }
        for (Map.Entry<String, Object> entry : inputMapping.entrySet()) {
            result.set(entry.getKey(), resolveValue(entry.getValue(), context));
        }
        return result;
    }

    private JsonNode resolveValue(Object value, JsonNode context) {
        if (value instanceof String s && s.startsWith("$.")) {
            return resolvePath(context, s.substring(2));
        }
        return objectMapper.valueToTree(value);
    }

    private JsonNode resolvePath(JsonNode context, String path) {
        JsonNode current = context;
        for (String segment : path.split("\\.")) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return com.fasterxml.jackson.databind.node.NullNode.getInstance();
            }
            current = current.get(segment);
        }
        return current == null ? com.fasterxml.jackson.databind.node.NullNode.getInstance() : current;
    }
}
