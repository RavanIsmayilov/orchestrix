package com.ravan.orchestrix.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.config.OrchestrixProperties;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.LeaseException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.security.TokenHasher;
import com.ravan.orchestrix.definition.dag.GraphAccessor;
import com.ravan.orchestrix.definition.dto.RetryPolicyDto;
import com.ravan.orchestrix.definition.dto.TaskDefinitionDto;
import com.ravan.orchestrix.definition.entity.WorkflowVersion;
import com.ravan.orchestrix.definition.repository.WorkflowVersionRepository;
import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.dto.ClaimedTaskResponse;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.execution.state.TaskStateMachine;
import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import com.ravan.orchestrix.retry.BackoffCalculator;
import com.ravan.orchestrix.worker.entity.Worker;
import com.ravan.orchestrix.worker.repository.WorkerRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskLeaseService {

    private final TaskExecutionRepository taskExecutionRepository;
    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final WorkflowVersionRepository workflowVersionRepository;
    private final WorkerRepository workerRepository;
    private final GraphAccessor graphAccessor;
    private final TaskStateMachine taskStateMachine;
    private final TaskGraphEngine taskGraphEngine;
    private final CompensationService compensationService;
    private final BackoffCalculator backoffCalculator;
    private final EventPublisherService eventPublisherService;
    private final AuditService auditService;
    private final OrchestrixMetrics metrics;
    private final OrchestrixProperties properties;
    private final TokenHasher tokenHasher;
    private final ObjectMapper objectMapper;

    public TaskLeaseService(TaskExecutionRepository taskExecutionRepository,
                             WorkflowExecutionRepository workflowExecutionRepository,
                             WorkflowVersionRepository workflowVersionRepository, WorkerRepository workerRepository,
                             GraphAccessor graphAccessor, TaskStateMachine taskStateMachine,
                             TaskGraphEngine taskGraphEngine, CompensationService compensationService,
                             BackoffCalculator backoffCalculator, EventPublisherService eventPublisherService,
                             AuditService auditService, OrchestrixMetrics metrics, OrchestrixProperties properties,
                             TokenHasher tokenHasher, ObjectMapper objectMapper) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.workflowVersionRepository = workflowVersionRepository;
        this.workerRepository = workerRepository;
        this.graphAccessor = graphAccessor;
        this.taskStateMachine = taskStateMachine;
        this.taskGraphEngine = taskGraphEngine;
        this.compensationService = compensationService;
        this.backoffCalculator = backoffCalculator;
        this.eventPublisherService = eventPublisherService;
        this.auditService = auditService;
        this.metrics = metrics;
        this.properties = properties;
        this.tokenHasher = tokenHasher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<ClaimedTaskResponse> claim(UUID tenantId, UUID workerId, List<String> queues, int maxTasks) {
        Worker worker = workerRepository.lockForCapacityUpdate(workerId, tenantId)
                .orElseThrow(() -> new NotFoundException("Worker not found: " + workerId));
        if (!worker.hasCapacity()) {
            return List.of();
        }
        int capacityRemaining = worker.getMaxConcurrency() - worker.getActiveTaskCount();
        int limit = Math.min(maxTasks, capacityRemaining);
        if (limit <= 0) {
            return List.of();
        }

        List<TaskExecution> candidates = taskExecutionRepository.claimCandidates(tenantId, queues, Instant.now(), limit);
        Instant leaseExpiresAt = Instant.now().plusSeconds(properties.getWorker().getLeaseDurationSeconds());

        var responses = new java.util.ArrayList<ClaimedTaskResponse>();
        for (TaskExecution task : candidates) {
            taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.LEASED);
            task.setStatus(TaskExecutionStatus.LEASED);
            task.setLeaseOwner(workerId);
            String leaseToken = tokenHasher.generateSecureToken();
            task.setLeaseToken(leaseToken);
            task.setLeaseExpiresAt(leaseExpiresAt);
            task.setHeartbeatAt(Instant.now());
            task.setAttempt(task.getAttempt() + 1);
            taskExecutionRepository.save(task);

            eventPublisherService.publish(tenantId, task.getId(), OrchestrixEventType.TASK_LEASED, null, null,
                    Map.of("taskKey", task.getTaskKey(), "workerId", workerId.toString(), "attempt", task.getAttempt()));

            responses.add(new ClaimedTaskResponse(task.getId(), task.getWorkflowExecutionId(), task.getTaskKey(),
                    task.getTaskType(), task.getInput(), task.getAttempt(), leaseToken, leaseExpiresAt));
        }

        worker.setActiveTaskCount(worker.getActiveTaskCount() + responses.size());
        workerRepository.save(worker);
        return responses;
    }

    @Transactional
    public void start(UUID tenantId, UUID workerId, UUID taskId, String leaseToken) {
        TaskExecution task = requireOwnedLease(tenantId, workerId, taskId, leaseToken);
        taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.RUNNING);
        task.setStatus(TaskExecutionStatus.RUNNING);
        task.setStartedAt(Instant.now());
        taskExecutionRepository.save(task);
    }

    @Transactional
    public void heartbeat(UUID tenantId, UUID workerId, UUID taskId, String leaseToken) {
        TaskExecution task = requireOwnedLease(tenantId, workerId, taskId, leaseToken);
        task.setHeartbeatAt(Instant.now());
        task.setLeaseExpiresAt(Instant.now().plusSeconds(properties.getWorker().getLeaseDurationSeconds()));
        taskExecutionRepository.save(task);
    }

    @Transactional
    public void extendLease(UUID tenantId, UUID workerId, UUID taskId, String leaseToken, long extraSeconds) {
        TaskExecution task = requireOwnedLease(tenantId, workerId, taskId, leaseToken);
        task.setLeaseExpiresAt(task.getLeaseExpiresAt().plusSeconds(extraSeconds));
        taskExecutionRepository.save(task);
    }

    @Transactional
    public void complete(UUID tenantId, UUID workerId, UUID taskId, String leaseToken, String completionId, JsonNode output) {
        TaskExecution task = taskExecutionRepository.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + taskId));

        if (task.getStatus() == TaskExecutionStatus.SUCCEEDED && completionId.equals(task.getLastCompletionId())) {
            return;
        }
        validateLeaseOwnership(task, workerId, leaseToken);
        WorkflowExecution execution = lockExecution(task);

        taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.SUCCEEDED);
        task.setStatus(TaskExecutionStatus.SUCCEEDED);
        task.setOutput(output == null ? objectMapper.createObjectNode() : output);
        task.setCompletedAt(Instant.now());
        task.setLastCompletionId(completionId);
        clearLease(task);
        taskExecutionRepository.save(task);

        releaseWorkerCapacity(tenantId, workerId);

        eventPublisherService.publish(tenantId, task.getId(), OrchestrixEventType.TASK_SUCCEEDED, null, null,
                Map.of("taskKey", task.getTaskKey()));

        progressExecution(task, execution);
    }

    @Transactional
    public void fail(UUID tenantId, UUID workerId, UUID taskId, String leaseToken, String completionId,
                      String errorCode, String errorMessage) {
        TaskExecution task = taskExecutionRepository.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + taskId));

        if (completionId.equals(task.getLastCompletionId())
                && (task.getStatus() == TaskExecutionStatus.RETRY_WAIT || task.getStatus() == TaskExecutionStatus.DEAD_LETTERED)) {
            return;
        }
        validateLeaseOwnership(task, workerId, leaseToken);
        WorkflowExecution execution = lockExecution(task);

        ObjectNode errorNode = objectMapper.createObjectNode();
        errorNode.put("code", errorCode);
        errorNode.put("message", errorMessage);
        task.setError(errorNode);
        task.setLastCompletionId(completionId);

        RetryPolicyDto policy = retryPolicyFor(task);
        int nextAttempt = task.getAttempt() + 1;
        boolean retryable = backoffCalculator.isRetryable(policy, nextAttempt, errorCode);

        taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.FAILED);
        task.setStatus(TaskExecutionStatus.FAILED);
        clearLease(task);

        if (retryable) {
            var delay = backoffCalculator.computeDelay(policy, nextAttempt);
            taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.RETRY_WAIT);
            task.setStatus(TaskExecutionStatus.RETRY_WAIT);
            task.setAvailableAt(Instant.now().plus(delay));
            taskExecutionRepository.save(task);
            metrics.taskRetried();
            eventPublisherService.publish(tenantId, task.getId(), OrchestrixEventType.TASK_RETRY_SCHEDULED, null, null,
                    Map.of("taskKey", task.getTaskKey(), "nextAttempt", nextAttempt, "delaySeconds", delay.toSeconds()));
        } else {
            taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.DEAD_LETTERED);
            task.setStatus(TaskExecutionStatus.DEAD_LETTERED);
            task.setCompletedAt(Instant.now());
            taskExecutionRepository.save(task);
            metrics.taskDeadLettered();
            eventPublisherService.publish(tenantId, task.getId(), OrchestrixEventType.TASK_DEAD_LETTERED, null, null,
                    Map.of("taskKey", task.getTaskKey(), "errorCode", String.valueOf(errorCode)));
        }

        releaseWorkerCapacity(tenantId, workerId);
        progressExecution(task, execution);
    }

    @Transactional
    public TaskExecution manualRetry(UUID tenantId, UUID actingUserId, UUID taskId) {
        TaskExecution task = taskExecutionRepository.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + taskId));
        if (task.getStatus() != TaskExecutionStatus.DEAD_LETTERED) {
            throw new ConflictException("Only dead-lettered tasks can be manually retried.");
        }
        taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.READY);
        task.setStatus(TaskExecutionStatus.READY);
        task.setAvailableAt(Instant.now());
        clearLease(task);
        taskExecutionRepository.save(task);
        auditService.record(tenantId, actingUserId, ActorType.USER, "TASK_MANUAL_RETRY", "TaskExecution", task.getId(), Map.of());
        eventPublisherService.publish(tenantId, task.getId(), OrchestrixEventType.TASK_READY, null, null,
                Map.of("taskKey", task.getTaskKey(), "manual", true));
        return task;
    }

    @Transactional
    public TaskExecution skip(UUID tenantId, UUID actingUserId, UUID taskId, String resolution) {
        TaskExecution task = taskExecutionRepository.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + taskId));
        if (task.getStatus() != TaskExecutionStatus.DEAD_LETTERED) {
            throw new ConflictException("Only dead-lettered tasks can be skipped.");
        }
        WorkflowExecution execution = lockExecution(task);
        ObjectNode output = objectMapper.createObjectNode();
        output.put("skipped", true);
        output.put("resolution", resolution == null ? "" : resolution);
        taskStateMachine.assertTransition(task.getStatus(), TaskExecutionStatus.SUCCEEDED);
        task.setStatus(TaskExecutionStatus.SUCCEEDED);
        task.setOutput(output);
        task.setCompletedAt(Instant.now());
        taskExecutionRepository.save(task);
        auditService.record(tenantId, actingUserId, ActorType.USER, "TASK_SKIPPED", "TaskExecution", task.getId(),
                Map.of("resolution", String.valueOf(resolution)));
        progressExecution(task, execution);
        return task;
    }

    private WorkflowExecution lockExecution(TaskExecution task) {
        return workflowExecutionRepository.lockById(task.getWorkflowExecutionId())
                .orElseThrow(() -> new NotFoundException("Workflow execution not found: " + task.getWorkflowExecutionId()));
    }

    private void progressExecution(TaskExecution task, WorkflowExecution execution) {
        WorkflowVersion version = workflowVersionRepository.findById(execution.getWorkflowVersionId())
                .orElseThrow(() -> new NotFoundException("Workflow version not found."));
        if (task.isCompensation()) {
            compensationService.checkCompensationCompletion(execution);
        } else {
            taskGraphEngine.advance(execution, version.getGraphDefinition());
        }
    }

    private RetryPolicyDto retryPolicyFor(TaskExecution task) {
        WorkflowExecution execution = workflowExecutionRepository.findById(task.getWorkflowExecutionId()).orElseThrow();
        WorkflowVersion version = workflowVersionRepository.findById(execution.getWorkflowVersionId()).orElseThrow();
        var graph = graphAccessor.parse(version.getGraphDefinition());
        String key = task.isCompensation() ? task.getTaskKey().substring(0, task.getTaskKey().indexOf(':')) : task.getTaskKey();
        TaskDefinitionDto def = graphAccessor.byKey(graph).get(key);
        return def != null && def.retryPolicy() != null ? def.retryPolicy() : RetryPolicyDto.defaultPolicy();
    }

    private TaskExecution requireOwnedLease(UUID tenantId, UUID workerId, UUID taskId, String leaseToken) {
        TaskExecution task = taskExecutionRepository.findByIdAndTenantId(taskId, tenantId)
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + taskId));
        validateLeaseOwnership(task, workerId, leaseToken);
        return task;
    }

    private void validateLeaseOwnership(TaskExecution task, UUID workerId, String leaseToken) {
        if (task.getLeaseOwner() == null || !task.getLeaseOwner().equals(workerId)
                || task.getLeaseToken() == null || !task.getLeaseToken().equals(leaseToken)) {
            throw new LeaseException("Task is not leased by this worker with the given lease token.");
        }
        if (task.getLeaseExpiresAt() != null && task.getLeaseExpiresAt().isBefore(Instant.now())) {
            throw new LeaseException("Lease has expired; task may have been reclaimed by another worker.");
        }
    }

    private void clearLease(TaskExecution task) {
        task.setLeaseOwner(null);
        task.setLeaseToken(null);
        task.setLeaseExpiresAt(null);
    }

    private void releaseWorkerCapacity(UUID tenantId, UUID workerId) {
        workerRepository.lockForCapacityUpdate(workerId, tenantId).ifPresent(worker -> {
            worker.setActiveTaskCount(Math.max(0, worker.getActiveTaskCount() - 1));
            workerRepository.save(worker);
        });
    }
}
