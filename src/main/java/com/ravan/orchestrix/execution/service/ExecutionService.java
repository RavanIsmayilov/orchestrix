package com.ravan.orchestrix.execution.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.IdempotencyConflictException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.security.TokenHasher;
import com.ravan.orchestrix.definition.entity.WorkflowVersion;
import com.ravan.orchestrix.definition.repository.WorkflowVersionRepository;
import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.execution.state.WorkflowStateMachine;
import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import com.ravan.orchestrix.workflow.entity.WorkflowStatus;
import com.ravan.orchestrix.workflow.repository.WorkflowDefinitionRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExecutionService {

    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowVersionRepository workflowVersionRepository;
    private final TaskGraphEngine taskGraphEngine;
    private final InputSchemaValidator inputSchemaValidator;
    private final WorkflowStateMachine workflowStateMachine;
    private final EventPublisherService eventPublisherService;
    private final TokenHasher tokenHasher;
    private final OrchestrixMetrics metrics;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;

    public ExecutionService(WorkflowExecutionRepository workflowExecutionRepository,
                             WorkflowDefinitionRepository workflowDefinitionRepository,
                             WorkflowVersionRepository workflowVersionRepository, TaskGraphEngine taskGraphEngine,
                             InputSchemaValidator inputSchemaValidator, WorkflowStateMachine workflowStateMachine,
                             EventPublisherService eventPublisherService, TokenHasher tokenHasher,
                             OrchestrixMetrics metrics, ObjectMapper objectMapper, EntityManager entityManager) {
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.workflowVersionRepository = workflowVersionRepository;
        this.taskGraphEngine = taskGraphEngine;
        this.inputSchemaValidator = inputSchemaValidator;
        this.workflowStateMachine = workflowStateMachine;
        this.eventPublisherService = eventPublisherService;
        this.tokenHasher = tokenHasher;
        this.metrics = metrics;
        this.objectMapper = objectMapper;
        this.entityManager = entityManager;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public WorkflowExecution createExecution(UUID tenantId, UUID workflowDefinitionId, String idempotencyKey,
                                              JsonNode input, String correlationId) {
        WorkflowDefinition definition = workflowDefinitionRepository.findByIdAndTenantId(workflowDefinitionId, tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow definition not found: " + workflowDefinitionId));
        if (definition.getStatus() != WorkflowStatus.PUBLISHED || definition.getCurrentVersion() == null) {
            throw new ConflictException("Workflow definition has no published version: " + workflowDefinitionId);
        }
        WorkflowVersion version = workflowVersionRepository
                .findByWorkflowDefinitionIdAndVersionNumberAndTenantId(definition.getId(), definition.getCurrentVersion(), tenantId)
                .orElseThrow(() -> new NotFoundException("Published workflow version not found."));

        String requestHash = tokenHasher.hash((input == null ? "null" : input.toString()));

        var existing = workflowExecutionRepository
                .findByTenantIdAndWorkflowDefinitionIdAndIdempotencyKey(tenantId, definition.getId(), idempotencyKey);
        if (existing.isPresent()) {
            WorkflowExecution current = existing.get();
            if (!current.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException(
                        "Idempotency key '" + idempotencyKey + "' was already used with a different payload.");
            }
            return current;
        }

        inputSchemaValidator.validate(version.getInputSchema(), input);

        WorkflowExecution execution = new WorkflowExecution();
        execution.setTenantId(tenantId);
        execution.setWorkflowDefinitionId(definition.getId());
        execution.setWorkflowVersionId(version.getId());
        execution.setIdempotencyKey(idempotencyKey);
        execution.setRequestHash(requestHash);
        execution.setStatus(WorkflowExecutionStatus.QUEUED);
        execution.setInput(input);
        execution.setCorrelationId(correlationId);

        long timeoutSeconds = definition.getDefaultTimeoutSeconds();
        execution.setDeadlineAt(Instant.now().plusSeconds(timeoutSeconds));

        try {
            execution = workflowExecutionRepository.saveAndFlush(execution);
        } catch (DataIntegrityViolationException e) {
            entityManager.clear();
            return workflowExecutionRepository
                    .findByTenantIdAndWorkflowDefinitionIdAndIdempotencyKey(tenantId, definition.getId(), idempotencyKey)
                    .orElseThrow(() -> e);
        }

        eventPublisherService.publish(tenantId, execution.getId(), OrchestrixEventType.EXECUTION_CREATED,
                correlationId, null, Map.of("workflowDefinitionId", definition.getId().toString(),
                        "workflowVersionId", version.getId().toString()));

        workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.RUNNING);
        execution.setStatus(WorkflowExecutionStatus.RUNNING);
        execution.setStartedAt(Instant.now());
        execution = workflowExecutionRepository.save(execution);
        eventPublisherService.publish(tenantId, execution.getId(), OrchestrixEventType.EXECUTION_STARTED,
                correlationId, null, Map.of());

        metrics.executionStarted();
        taskGraphEngine.bootstrap(execution, version.getGraphDefinition());
        return execution;
    }

    @Transactional(readOnly = true)
    public WorkflowExecution getById(UUID tenantId, UUID id) {
        return workflowExecutionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow execution not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<WorkflowExecution> list(UUID tenantId, UUID workflowDefinitionId, WorkflowExecutionStatus status, Pageable pageable) {
        if (workflowDefinitionId != null && status != null) {
            return workflowExecutionRepository.findByTenantIdAndWorkflowDefinitionIdAndStatus(tenantId,
                    workflowDefinitionId, status, pageable);
        }
        if (workflowDefinitionId != null) {
            return workflowExecutionRepository.findByTenantIdAndWorkflowDefinitionId(tenantId, workflowDefinitionId, pageable);
        }
        if (status != null) {
            return workflowExecutionRepository.findByTenantIdAndStatus(tenantId, status, pageable);
        }
        return workflowExecutionRepository.findByTenantId(tenantId, pageable);
    }

    @Transactional
    public WorkflowExecution cancel(UUID tenantId, UUID id) {
        WorkflowExecution execution = getById(tenantId, id);
        if (workflowStateMachine.isTerminal(execution.getStatus())) {
            throw new ConflictException("Cannot cancel a workflow execution already in terminal state "
                    + execution.getStatus());
        }
        workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.CANCELLING);
        execution.setStatus(WorkflowExecutionStatus.CANCELLING);
        execution = workflowExecutionRepository.save(execution);
        return execution;
    }
}
