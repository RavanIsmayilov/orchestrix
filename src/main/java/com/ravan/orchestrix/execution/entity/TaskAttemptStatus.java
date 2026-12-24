package com.ravan.orchestrix.execution.entity;

public enum TaskAttemptStatus {
    RUNNING,
    SUCCEEDED,
    FAILED,
    LEASE_EXPIRED,
    CANCELLED
}
