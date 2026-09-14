package com.ravan.orchestrix.definition.dsl;

import com.ravan.orchestrix.common.exception.ValidationException;
import java.util.List;
import java.util.Set;

final class ConditionParser {

    private static final Set<ConditionTokenType> COMPARATORS = Set.of(
            ConditionTokenType.EQ, ConditionTokenType.NEQ, ConditionTokenType.LT,
            ConditionTokenType.GT, ConditionTokenType.LTE, ConditionTokenType.GTE);

    private final List<ConditionToken> tokens;
    private int pos;

    ConditionParser(List<ConditionToken> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    ConditionNode parse() {
        ConditionNode node = parseOr();
        expect(ConditionTokenType.EOF);
        return node;
    }

    private ConditionNode parseOr() {
        ConditionNode left = parseAnd();
        while (current().type() == ConditionTokenType.OR) {
            advance();
            ConditionNode right = parseAnd();
            left = new ConditionNode.Or(left, right);
        }
        return left;
    }

    private ConditionNode parseAnd() {
        ConditionNode left = parseNot();
        while (current().type() == ConditionTokenType.AND) {
            advance();
            ConditionNode right = parseNot();
            left = new ConditionNode.And(left, right);
        }
        return left;
    }

    private ConditionNode parseNot() {
        if (current().type() == ConditionTokenType.NOT) {
            advance();
            return new ConditionNode.Not(parseNot());
        }
        return parsePrimary();
    }

    private ConditionNode parsePrimary() {
        if (current().type() == ConditionTokenType.LPAREN) {
            advance();
            ConditionNode inner = parseOr();
            expect(ConditionTokenType.RPAREN);
            return inner;
        }
        return parseComparison();
    }

    private ConditionNode parseComparison() {
        ConditionNode.Operand left = parseOperand();
        ConditionToken opToken = current();
        if (!COMPARATORS.contains(opToken.type())) {
            throw new ValidationException("Expected comparison operator, got '" + opToken.text() + "'.");
        }
        advance();
        ConditionNode.Operand right = parseOperand();
        return new ConditionNode.Comparison(left, opToken.type(), right);
    }

    private ConditionNode.Operand parseOperand() {
        ConditionToken token = current();
        return switch (token.type()) {
            case IDENTIFIER -> {
                advance();
                yield new ConditionNode.Operand.FieldPath(token.text());
            }
            case STRING -> {
                advance();
                yield new ConditionNode.Operand.StringLiteral(token.text());
            }
            case NUMBER -> {
                advance();
                yield new ConditionNode.Operand.NumberLiteral(Double.parseDouble(token.text()));
            }
            case BOOLEAN -> {
                advance();
                yield new ConditionNode.Operand.BooleanLiteral(Boolean.parseBoolean(token.text()));
            }
            case NULL -> {
                advance();
                yield new ConditionNode.Operand.NullLiteral();
            }
            default -> throw new ValidationException("Expected operand, got '" + token.text() + "'.");
        };
    }

    private ConditionToken current() {
        return tokens.get(pos);
    }

    private void advance() {
        pos++;
    }

    private void expect(ConditionTokenType type) {
        if (current().type() != type) {
            throw new ValidationException("Expected token " + type + " but got '" + current().text() + "'.");
        }
        advance();
    }
}
