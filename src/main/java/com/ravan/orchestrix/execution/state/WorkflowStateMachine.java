package com.ravan.orchestrix.execution.state;

import com.ravan.orchestrix.common.exception.InvalidStateTransitionException;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

import static com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus.*;

@Component
public class WorkflowStateMachine {

    private static final Map<WorkflowExecutionStatus, Set<WorkflowExecutionStatus>> TRANSITIONS = new EnumMap<>(WorkflowExecutionStatus.class);

    static {
        TRANSITIONS.put(QUEUED, EnumSet.of(RUNNING, CANCELLING, CANCELLED));
        TRANSITIONS.put(RUNNING, EnumSet.of(SUCCEEDED, FAILED, CANCELLING, TIMED_OUT, COMPENSATING));
        TRANSITIONS.put(CANCELLING, EnumSet.of(CANCELLED));
        TRANSITIONS.put(FAILED, EnumSet.of(RUNNING, COMPENSATING));
        TRANSITIONS.put(COMPENSATING, EnumSet.of(COMPENSATED));
        TRANSITIONS.put(SUCCEEDED, EnumSet.noneOf(WorkflowExecutionStatus.class));
        TRANSITIONS.put(CANCELLED, EnumSet.noneOf(WorkflowExecutionStatus.class));
        TRANSITIONS.put(TIMED_OUT, EnumSet.of(COMPENSATING));
        TRANSITIONS.put(COMPENSATED, EnumSet.noneOf(WorkflowExecutionStatus.class));
    }

    public static final Set<WorkflowExecutionStatus> TERMINAL = EnumSet.of(SUCCEEDED, CANCELLED, COMPENSATED);

    public void assertTransition(WorkflowExecutionStatus from, WorkflowExecutionStatus to) {
        if (from == to) {
            return;
        }
        Set<WorkflowExecutionStatus> allowed = TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new InvalidStateTransitionException(
                    "Cannot transition workflow execution from " + from + " to " + to);
        }
    }

    public boolean isTerminal(WorkflowExecutionStatus status) {
        return TERMINAL.contains(status);
    }
}
