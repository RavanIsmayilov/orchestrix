package com.ravan.orchestrix.definition.dsl;

enum ConditionTokenType {
    IDENTIFIER,
    STRING,
    NUMBER,
    BOOLEAN,
    NULL,
    EQ,
    NEQ,
    LT,
    GT,
    LTE,
    GTE,
    AND,
    OR,
    NOT,
    LPAREN,
    RPAREN,
    EOF
}
