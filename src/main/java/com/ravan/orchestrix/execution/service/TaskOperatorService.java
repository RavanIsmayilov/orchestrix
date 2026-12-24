package com.ravan.orchestrix.execution.service;

import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.definition.repository.WorkflowVersionRepository;
import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.execution.state.TaskStateMachine;
import com.ravan.orchestrix.execution.state.WorkflowStateMachine;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@Transactional
public class TaskOperatorService {

    private static final Set<TaskExecutionStatus> WAITING_FOR_OPERATOR =
            EnumSet.of(TaskExecutionStatus.RETRY_WAIT, TaskExecutionStatus.DEAD_LETTERED);

    private final TaskExecutionRepository tasks;
    private final WorkflowExecutionRepository executions;
    private final WorkflowVersionRepository versions;
    private final TaskStateMachine taskStates;
    private final WorkflowStateMachine executionStates;
    private final TaskGraphEngine graphEngine;
    private final CompensationService compensation;
    private final AuditService audit;
    private final EventPublisherService events;
    private final ObjectMapper objectMapper;

    public TaskOperatorService(TaskExecutionRepository tasks, WorkflowExecutionRepository executions,
                               WorkflowVersionRepository versions, TaskStateMachine taskStates,
                               WorkflowStateMachine executionStates, TaskGraphEngine graphEngine,
                               CompensationService compensation, AuditService audit, EventPublisherService events,
                               ObjectMapper objectMapper) {
        this.tasks = tasks;
        this.executions = executions;
        this.versions = versions;
        this.taskStates = taskStates;
        this.executionStates = executionStates;
        this.graphEngine = graphEngine;
        this.compensation = compensation;
        this.audit = audit;
        this.events = events;
        this.objectMapper = objectMapper;
    }

    public TaskExecution retry(UUID tenantId, UUID userId, UUID taskId) {
        TaskExecution task = requireWaitingTask(tenantId, taskId);
        WorkflowExecution execution = resumeExecution(task);

        moveTo(task, TaskExecutionStatus.READY);
        task.setAvailableAt(Instant.now());
        task.setCompletedAt(null);

        audit.record(tenantId, userId, ActorType.USER, "TASK_MANUAL_RETRY", "TaskExecution", taskId, Map.of());
        events.publish(tenantId, taskId, OrchestrixEventType.TASK_READY, null, null,
                Map.of("taskKey", task.getTaskKey(), "manual", true));
        progress(task, execution);
        return task;
    }

    public TaskExecution skip(UUID tenantId, UUID userId, UUID taskId, String resolution) {
        TaskExecution task = requireWaitingTask(tenantId, taskId);
        WorkflowExecution execution = resumeExecution(task);
        String reason = resolution == null ? "" : resolution;

        moveTo(task, TaskExecutionStatus.SUCCEEDED);
        task.setOutput(objectMapper.createObjectNode().put("skipped", true).put("resolution", reason));
        task.setCompletedAt(Instant.now());

        audit.record(tenantId, userId, ActorType.USER, "TASK_SKIPPED", "TaskExecution", taskId,
                Map.of("resolution", reason));
        progress(task, execution);
        return task;
    }

    private TaskExecution requireWaitingTask(UUID tenantId, UUID taskId) {
        TaskExecution task = tasks.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + taskId));
        if (!WAITING_FOR_OPERATOR.contains(task.getStatus())) {
            throw new ConflictException("Only a task that waits for a retry or is in dead letter can be changed.");
        }
        return task;
    }

    private WorkflowExecution resumeExecution(TaskExecution task) {
        WorkflowExecution execution = executions.lockById(task.getWorkflowExecutionId())
                .orElseThrow(() -> new NotFoundException("Workflow execution not found."));
        WorkflowExecutionStatus expected = task.isCompensation()
                ? WorkflowExecutionStatus.COMPENSATING : WorkflowExecutionStatus.RUNNING;
        if (execution.getStatus() == WorkflowExecutionStatus.FAILED && !task.isCompensation()) {
            reopen(execution);
        }
        if (execution.getStatus() != expected) {
            throw new ConflictException("The execution is already " + execution.getStatus()
                    + ". Start a new execution instead.");
        }
        if (task.getStatus() == TaskExecutionStatus.DEAD_LETTERED) {
            unblockCancelledTasks(execution);
        }
        return execution;
    }

    private void reopen(WorkflowExecution execution) {
        executionStates.assertTransition(execution.getStatus(), WorkflowExecutionStatus.RUNNING);
        Duration timeLimit = Duration.between(execution.getCreatedAt(), execution.getDeadlineAt());
        execution.setStatus(WorkflowExecutionStatus.RUNNING);
        execution.setDeadlineAt(Instant.now().plus(timeLimit));
        execution.setCompletedAt(null);
        execution.setError(null);
    }

    private void unblockCancelledTasks(WorkflowExecution execution) {
        tasks.findByWorkflowExecutionId(execution.getId()).stream()
                .filter(task -> !task.isCompensation() && task.getStatus() == TaskExecutionStatus.CANCELLED)
                .forEach(task -> {
                    moveTo(task, TaskExecutionStatus.BLOCKED);
                    task.setCompletedAt(null);
                });
    }

    private void progress(TaskExecution task, WorkflowExecution execution) {
        if (task.isCompensation()) {
            compensation.checkCompensationCompletion(execution);
            return;
        }
        graphEngine.advance(execution, versions.findById(execution.getWorkflowVersionId())
                .orElseThrow(() -> new NotFoundException("Workflow version not found.")).getGraphDefinition());
    }

    private void moveTo(TaskExecution task, TaskExecutionStatus status) {
        taskStates.assertTransition(task.getStatus(), status);
        task.setStatus(status);
    }
}
