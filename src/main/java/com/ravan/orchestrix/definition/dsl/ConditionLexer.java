package com.ravan.orchestrix.definition.dsl;

import com.ravan.orchestrix.common.exception.ValidationException;
import java.util.ArrayList;
import java.util.List;

final class ConditionLexer {

    private final String source;
    private int pos;

    ConditionLexer(String source) {
        this.source = source;
        this.pos = 0;
    }

    List<ConditionToken> tokenize() {
        List<ConditionToken> tokens = new ArrayList<>();
        while (true) {
            skipWhitespace();
            if (pos >= source.length()) {
                tokens.add(new ConditionToken(ConditionTokenType.EOF, ""));
                break;
            }
            char c = source.charAt(pos);
            if (c == '(') {
                tokens.add(new ConditionToken(ConditionTokenType.LPAREN, "("));
                pos++;
            } else if (c == ')') {
                tokens.add(new ConditionToken(ConditionTokenType.RPAREN, ")"));
                pos++;
            } else if (c == '=' && peek(1) == '=') {
                tokens.add(new ConditionToken(ConditionTokenType.EQ, "=="));
                pos += 2;
            } else if (c == '!' && peek(1) == '=') {
                tokens.add(new ConditionToken(ConditionTokenType.NEQ, "!="));
                pos += 2;
            } else if (c == '<' && peek(1) == '=') {
                tokens.add(new ConditionToken(ConditionTokenType.LTE, "<="));
                pos += 2;
            } else if (c == '>' && peek(1) == '=') {
                tokens.add(new ConditionToken(ConditionTokenType.GTE, ">="));
                pos += 2;
            } else if (c == '<') {
                tokens.add(new ConditionToken(ConditionTokenType.LT, "<"));
                pos++;
            } else if (c == '>') {
                tokens.add(new ConditionToken(ConditionTokenType.GT, ">"));
                pos++;
            } else if (c == '\'' || c == '"') {
                tokens.add(readString(c));
            } else if (Character.isDigit(c) || (c == '-' && Character.isDigit(peek(1)))) {
                tokens.add(readNumber());
            } else if (Character.isLetter(c) || c == '_') {
                tokens.add(readIdentifierOrKeyword());
            } else {
                throw new ValidationException("Unexpected character in condition expression: '" + c + "'");
            }
        }
        return tokens;
    }

    private char peek(int offset) {
        int idx = pos + offset;
        return idx < source.length() ? source.charAt(idx) : '\0';
    }

    private void skipWhitespace() {
        while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) {
            pos++;
        }
    }

    private ConditionToken readString(char quote) {
        pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && source.charAt(pos) != quote) {
            sb.append(source.charAt(pos));
            pos++;
        }
        if (pos >= source.length()) {
            throw new ValidationException("Unterminated string literal in condition expression.");
        }
        pos++;
        return new ConditionToken(ConditionTokenType.STRING, sb.toString());
    }

    private ConditionToken readNumber() {
        int start = pos;
        if (source.charAt(pos) == '-') {
            pos++;
        }
        while (pos < source.length() && (Character.isDigit(source.charAt(pos)) || source.charAt(pos) == '.')) {
            pos++;
        }
        return new ConditionToken(ConditionTokenType.NUMBER, source.substring(start, pos));
    }

    private ConditionToken readIdentifierOrKeyword() {
        int start = pos;
        while (pos < source.length() && (Character.isLetterOrDigit(source.charAt(pos))
                || source.charAt(pos) == '_' || source.charAt(pos) == '.')) {
            pos++;
        }
        String text = source.substring(start, pos);
        return switch (text.toUpperCase()) {
            case "AND" -> new ConditionToken(ConditionTokenType.AND, text);
            case "OR" -> new ConditionToken(ConditionTokenType.OR, text);
            case "NOT" -> new ConditionToken(ConditionTokenType.NOT, text);
            case "TRUE", "FALSE" -> new ConditionToken(ConditionTokenType.BOOLEAN, text);
            case "NULL" -> new ConditionToken(ConditionTokenType.NULL, text);
            default -> new ConditionToken(ConditionTokenType.IDENTIFIER, text);
        };
    }
}
