package com.ravan.orchestrix.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ravan.orchestrix.common.exception.ValidationException;
import java.util.Iterator;
import org.springframework.stereotype.Component;

@Component
public class InputSchemaValidator {

    public void validate(JsonNode schema, JsonNode input) {
        if (schema == null || schema.isMissingNode() || schema.isNull()) {
            return;
        }
        JsonNode effectiveInput = input == null ? com.fasterxml.jackson.databind.node.NullNode.getInstance() : input;
        validateNode(schema, effectiveInput, "$");
    }

    private void validateNode(JsonNode schema, JsonNode value, String path) {
        JsonNode typeNode = schema.get("type");
        if (typeNode != null && !typeNode.isNull()) {
            checkType(typeNode.asText(), value, path);
        }

        JsonNode requiredNode = schema.get("required");
        if (requiredNode != null && requiredNode.isArray()) {
            for (JsonNode req : requiredNode) {
                String fieldName = req.asText();
                if (!value.has(fieldName) || value.get(fieldName).isNull()) {
                    throw new ValidationException("Missing required field '" + fieldName + "' at " + path);
                }
            }
        }

        JsonNode properties = schema.get("properties");
        if (properties != null && properties.isObject() && value.isObject()) {
            Iterator<String> fieldNames = properties.fieldNames();
            while (fieldNames.hasNext()) {
                String field = fieldNames.next();
                JsonNode fieldSchema = properties.get(field);
                JsonNode fieldValue = value.get(field);
                if (fieldValue != null && !fieldValue.isNull()) {
                    validateNode(fieldSchema, fieldValue, path + "." + field);
                }
            }
        }
    }

    private void checkType(String expectedType, JsonNode value, String path) {
        boolean matches = switch (expectedType) {
            case "object" -> value.isObject();
            case "array" -> value.isArray();
            case "string" -> value.isTextual();
            case "number" -> value.isNumber();
            case "integer" -> value.isIntegralNumber();
            case "boolean" -> value.isBoolean();
            case "null" -> value.isNull();
            default -> true;
        };
        if (!matches) {
            throw new ValidationException("Field at " + path + " expected type '" + expectedType
                    + "' but got '" + value.getNodeType() + "'.");
        }
    }
}
