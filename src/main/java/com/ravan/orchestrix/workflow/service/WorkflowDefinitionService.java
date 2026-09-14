package com.ravan.orchestrix.workflow.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.exception.ValidationException;
import com.ravan.orchestrix.definition.dag.DagValidator;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import com.ravan.orchestrix.workflow.entity.WorkflowStatus;
import com.ravan.orchestrix.workflow.repository.WorkflowDefinitionRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowDefinitionService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final DagValidator dagValidator;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public WorkflowDefinitionService(WorkflowDefinitionRepository workflowDefinitionRepository,
                                      DagValidator dagValidator, ObjectMapper objectMapper, AuditService auditService) {
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.dagValidator = dagValidator;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Transactional
    public WorkflowDefinition create(UUID tenantId, UUID actingUserId, String name, String key, String description,
                                      Integer concurrencyLimit, Long defaultTimeoutSeconds,
                                      GraphDefinitionDto graph, Map<String, Object> inputSchema) {
        if (workflowDefinitionRepository.existsByTenantIdAndKey(tenantId, key)) {
            throw new ConflictException("Workflow key already exists: " + key);
        }
        if (graph != null) {
            dagValidator.validateAndTopologicallySort(graph);
        }
        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setTenantId(tenantId);
        definition.setName(name);
        definition.setKey(key);
        definition.setDescription(description);
        definition.setStatus(WorkflowStatus.DRAFT);
        definition.setConcurrencyLimit(concurrencyLimit);
        if (defaultTimeoutSeconds != null) {
            definition.setDefaultTimeoutSeconds(defaultTimeoutSeconds);
        }
        if (graph != null) {
            definition.setDraftGraph(objectMapper.valueToTree(graph));
        }
        if (inputSchema != null) {
            definition.setDraftInputSchema(objectMapper.valueToTree(inputSchema));
        }
        definition = workflowDefinitionRepository.save(definition);
        auditService.record(tenantId, actingUserId, ActorType.USER, "WORKFLOW_CREATED", "WorkflowDefinition",
                definition.getId(), Map.of("key", key));
        return definition;
    }

    @Transactional(readOnly = true)
    public WorkflowDefinition getById(UUID tenantId, UUID id) {
        return workflowDefinitionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow definition not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<WorkflowDefinition> list(UUID tenantId, Pageable pageable) {
        return workflowDefinitionRepository.findByTenantId(tenantId, pageable);
    }

    @Transactional
    public WorkflowDefinition updateDraft(UUID tenantId, UUID actingUserId, UUID id, String name, String description,
                                           Integer concurrencyLimit, Long defaultTimeoutSeconds,
                                           GraphDefinitionDto graph, Map<String, Object> inputSchema) {
        WorkflowDefinition definition = getById(tenantId, id);
        if (definition.getStatus() == WorkflowStatus.ARCHIVED) {
            throw new ConflictException("Cannot edit an archived workflow definition.");
        }
        dagValidator.validateAndTopologicallySort(graph);
        if (name != null) {
            definition.setName(name);
        }
        if (description != null) {
            definition.setDescription(description);
        }
        if (concurrencyLimit != null) {
            definition.setConcurrencyLimit(concurrencyLimit);
        }
        if (defaultTimeoutSeconds != null) {
            definition.setDefaultTimeoutSeconds(defaultTimeoutSeconds);
        }
        definition.setDraftGraph(objectMapper.valueToTree(graph));
        if (inputSchema != null) {
            definition.setDraftInputSchema(objectMapper.valueToTree(inputSchema));
        }
        definition = workflowDefinitionRepository.save(definition);
        auditService.record(tenantId, actingUserId, ActorType.USER, "WORKFLOW_DRAFT_UPDATED", "WorkflowDefinition",
                definition.getId(), Map.of());
        return definition;
    }

    @Transactional
    public WorkflowDefinition archive(UUID tenantId, UUID actingUserId, UUID id) {
        WorkflowDefinition definition = getById(tenantId, id);
        definition.setStatus(WorkflowStatus.ARCHIVED);
        definition = workflowDefinitionRepository.save(definition);
        auditService.record(tenantId, actingUserId, ActorType.USER, "WORKFLOW_ARCHIVED", "WorkflowDefinition",
                definition.getId(), Map.of());
        return definition;
    }

    public GraphDefinitionDto parseGraph(JsonNode node) {
        if (node == null) {
            throw new ValidationException("Workflow definition has no draft graph to publish.");
        }
        return objectMapper.convertValue(node, GraphDefinitionDto.class);
    }
}
