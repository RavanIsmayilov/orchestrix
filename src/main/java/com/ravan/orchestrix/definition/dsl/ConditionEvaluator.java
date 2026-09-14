package com.ravan.orchestrix.definition.dsl;

import com.fasterxml.jackson.databind.JsonNode;
import com.ravan.orchestrix.common.exception.ValidationException;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ConditionEvaluator {

    public boolean evaluate(String expression, JsonNode context) {
        if (expression == null || expression.isBlank()) {
            return true;
        }
        ConditionNode ast = parse(expression);
        return evalNode(ast, context);
    }

    public void validateSyntax(String expression) {
        if (expression == null || expression.isBlank()) {
            return;
        }
        parse(expression);
    }

    private ConditionNode parse(String expression) {
        List<ConditionToken> tokens = new ConditionLexer(expression).tokenize();
        return new ConditionParser(tokens).parse();
    }

    private boolean evalNode(ConditionNode node, JsonNode context) {
        if (node instanceof ConditionNode.And and) {
            return evalNode(and.left(), context) && evalNode(and.right(), context);
        }
        if (node instanceof ConditionNode.Or or) {
            return evalNode(or.left(), context) || evalNode(or.right(), context);
        }
        if (node instanceof ConditionNode.Not not) {
            return !evalNode(not.operand(), context);
        }
        if (node instanceof ConditionNode.Comparison comparison) {
            return evalComparison(comparison, context);
        }
        throw new ValidationException("Unknown condition node type: " + node.getClass());
    }

    private boolean evalComparison(ConditionNode.Comparison comparison, JsonNode context) {
        Object left = resolve(comparison.left(), context);
        Object right = resolve(comparison.right(), context);
        return switch (comparison.operator()) {
            case EQ -> looseEquals(left, right);
            case NEQ -> !looseEquals(left, right);
            case LT -> compareNumeric(left, right) < 0;
            case GT -> compareNumeric(left, right) > 0;
            case LTE -> compareNumeric(left, right) <= 0;
            case GTE -> compareNumeric(left, right) >= 0;
            default -> throw new ValidationException("Not a comparison operator: " + comparison.operator());
        };
    }

    private Object resolve(ConditionNode.Operand operand, JsonNode context) {
        if (operand instanceof ConditionNode.Operand.FieldPath fieldPath) {
            return resolvePath(context, fieldPath.path());
        }
        if (operand instanceof ConditionNode.Operand.StringLiteral s) {
            return s.value();
        }
        if (operand instanceof ConditionNode.Operand.NumberLiteral n) {
            return n.value();
        }
        if (operand instanceof ConditionNode.Operand.BooleanLiteral b) {
            return b.value();
        }
        if (operand instanceof ConditionNode.Operand.NullLiteral) {
            return null;
        }
        throw new ValidationException("Unknown operand type: " + operand.getClass());
    }

    private Object resolvePath(JsonNode context, String path) {
        if (context == null) {
            return null;
        }
        JsonNode current = context;
        for (String segment : path.split("\\.")) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            current = current.get(segment);
        }
        if (current == null || current.isMissingNode() || current.isNull()) {
            return null;
        }
        if (current.isTextual()) {
            return current.textValue();
        }
        if (current.isBoolean()) {
            return current.booleanValue();
        }
        if (current.isNumber()) {
            return current.doubleValue();
        }
        return current.toString();
    }

    private boolean looseEquals(Object left, Object right) {
        if (left == null || right == null) {
            return left == right;
        }
        if (left instanceof Double || right instanceof Double) {
            try {
                return toDouble(left) == toDouble(right);
            } catch (NumberFormatException e) {
                return left.equals(right);
            }
        }
        return String.valueOf(left).equals(String.valueOf(right));
    }

    private int compareNumeric(Object left, Object right) {
        return Double.compare(toDouble(left), toDouble(right));
    }

    private double toDouble(Object value) {
        if (value == null) {
            throw new ValidationException("Cannot compare null value numerically.");
        }
        if (value instanceof Double d) {
            return d;
        }
        if (value instanceof Boolean b) {
            return b ? 1.0 : 0.0;
        }
        return Double.parseDouble(String.valueOf(value));
    }
}
