package com.ravan.orchestrix.execution.entity;

public enum WorkflowExecutionStatus {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLING,
    CANCELLED,
    TIMED_OUT,
    COMPENSATING,
    COMPENSATED
}
