package com.ravan.orchestrix.definition.dsl;

sealed interface ConditionNode {

    record And(ConditionNode left, ConditionNode right) implements ConditionNode {
    }

    record Or(ConditionNode left, ConditionNode right) implements ConditionNode {
    }

    record Not(ConditionNode operand) implements ConditionNode {
    }

    record Comparison(Operand left, ConditionTokenType operator, Operand right) implements ConditionNode {
    }

    sealed interface Operand {
        record FieldPath(String path) implements Operand {
        }

        record StringLiteral(String value) implements Operand {
        }

        record NumberLiteral(double value) implements Operand {
        }

        record BooleanLiteral(boolean value) implements Operand {
        }

        record NullLiteral() implements Operand {
        }
    }
}
