package com.ravan.orchestrix.execution.service;

import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.TaskAttemptStatus;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.execution.state.WorkflowStateMachine;
import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ExecutionLifecycleScheduler {

    private static final Set<TaskExecutionStatus> CANCELLABLE_IMMEDIATELY =
            EnumSet.of(TaskExecutionStatus.BLOCKED, TaskExecutionStatus.READY, TaskExecutionStatus.RETRY_WAIT,
                    TaskExecutionStatus.DEAD_LETTERED);

    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final WorkflowStateMachine workflowStateMachine;
    private final EventPublisherService eventPublisherService;
    private final TaskAttemptRecorder attemptRecorder;
    private final OrchestrixMetrics metrics;

    public ExecutionLifecycleScheduler(WorkflowExecutionRepository workflowExecutionRepository,
                                        TaskExecutionRepository taskExecutionRepository,
                                        WorkflowStateMachine workflowStateMachine,
                                        EventPublisherService eventPublisherService,
                                        TaskAttemptRecorder attemptRecorder, OrchestrixMetrics metrics) {
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.taskExecutionRepository = taskExecutionRepository;
        this.workflowStateMachine = workflowStateMachine;
        this.eventPublisherService = eventPublisherService;
        this.attemptRecorder = attemptRecorder;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "10000")
    @SchedulerLock(name = "orchestrix-sweep-timeouts")
    @Transactional
    public void sweepTimeouts() {
        for (WorkflowExecution execution : workflowExecutionRepository.findTimedOut(Instant.now())) {
            workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.TIMED_OUT);
            execution.setStatus(WorkflowExecutionStatus.TIMED_OUT);
            execution.setCompletedAt(Instant.now());
            workflowExecutionRepository.save(execution);
            metrics.executionFailed();
            for (TaskExecution task : taskExecutionRepository.findByWorkflowExecutionId(execution.getId())) {
                if (!isTerminal(task.getStatus())) {
                    attemptRecorder.finished(task, TaskAttemptStatus.CANCELLED);
                    task.setStatus(TaskExecutionStatus.CANCELLED);
                    task.setCompletedAt(Instant.now());
                    taskExecutionRepository.save(task);
                }
            }
            eventPublisherService.publish(execution.getTenantId(), execution.getId(), OrchestrixEventType.EXECUTION_FAILED,
                    null, null, Map.of("reason", "timeout"));
        }
    }

    @Scheduled(fixedDelayString = "10000")
    @SchedulerLock(name = "orchestrix-sweep-cancellations")
    @Transactional
    public void sweepCancellations() {
        List<WorkflowExecution> cancelling = workflowExecutionRepository
                .findByStatus(WorkflowExecutionStatus.CANCELLING);
        for (WorkflowExecution execution : cancelling) {
            List<TaskExecution> tasks = taskExecutionRepository.findByWorkflowExecutionId(execution.getId());
            boolean anyInFlight = false;
            for (TaskExecution task : tasks) {
                if (CANCELLABLE_IMMEDIATELY.contains(task.getStatus())) {
                    task.setStatus(TaskExecutionStatus.CANCELLED);
                    task.setCompletedAt(Instant.now());
                    taskExecutionRepository.save(task);
                } else if (!isTerminal(task.getStatus())) {
                    anyInFlight = true;
                }
            }
            if (!anyInFlight) {
                workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.CANCELLED);
                execution.setStatus(WorkflowExecutionStatus.CANCELLED);
                execution.setCompletedAt(Instant.now());
                workflowExecutionRepository.save(execution);
            }
        }
    }

    private boolean isTerminal(TaskExecutionStatus status) {
        return status == TaskExecutionStatus.SUCCEEDED || status == TaskExecutionStatus.CANCELLED
                || status == TaskExecutionStatus.DEAD_LETTERED || status == TaskExecutionStatus.COMPENSATED;
    }
}
