package com.ravan.orchestrix.execution.state;

import com.ravan.orchestrix.common.exception.InvalidStateTransitionException;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

import static com.ravan.orchestrix.execution.entity.TaskExecutionStatus.*;

@Component
public class TaskStateMachine {

    private static final Map<TaskExecutionStatus, Set<TaskExecutionStatus>> TRANSITIONS = new EnumMap<>(TaskExecutionStatus.class);

    static {
        TRANSITIONS.put(BLOCKED, EnumSet.of(READY, CANCELLED));
        TRANSITIONS.put(READY, EnumSet.of(LEASED, CANCELLED));
        TRANSITIONS.put(LEASED, EnumSet.of(RUNNING, READY, CANCELLED, TIMED_OUT));
        TRANSITIONS.put(RUNNING, EnumSet.of(SUCCEEDED, FAILED, CANCELLED, TIMED_OUT));
        TRANSITIONS.put(FAILED, EnumSet.of(RETRY_WAIT, DEAD_LETTERED, COMPENSATING));
        TRANSITIONS.put(RETRY_WAIT, EnumSet.of(READY, CANCELLED, DEAD_LETTERED));
        TRANSITIONS.put(DEAD_LETTERED, EnumSet.of(READY));
        TRANSITIONS.put(TIMED_OUT, EnumSet.of(RETRY_WAIT, DEAD_LETTERED, COMPENSATING));
        TRANSITIONS.put(SUCCEEDED, EnumSet.of(COMPENSATING));
        TRANSITIONS.put(COMPENSATING, EnumSet.of(COMPENSATED, FAILED));
        TRANSITIONS.put(COMPENSATED, EnumSet.noneOf(TaskExecutionStatus.class));
        TRANSITIONS.put(CANCELLED, EnumSet.noneOf(TaskExecutionStatus.class));
    }

    public static final Set<TaskExecutionStatus> TERMINAL = EnumSet.of(SUCCEEDED, CANCELLED, DEAD_LETTERED, COMPENSATED);

    public void assertTransition(TaskExecutionStatus from, TaskExecutionStatus to) {
        if (from == to) {
            return;
        }
        Set<TaskExecutionStatus> allowed = TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new InvalidStateTransitionException("Cannot transition task execution from " + from + " to " + to);
        }
    }

    public boolean isTerminal(TaskExecutionStatus status) {
        return TERMINAL.contains(status);
    }
}
