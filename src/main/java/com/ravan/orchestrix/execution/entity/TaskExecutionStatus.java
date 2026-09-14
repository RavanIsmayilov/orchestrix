package com.ravan.orchestrix.execution.entity;

public enum TaskExecutionStatus {
    BLOCKED,
    READY,
    LEASED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    RETRY_WAIT,
    CANCELLED,
    TIMED_OUT,
    DEAD_LETTERED,
    COMPENSATING,
    COMPENSATED
}
