package com.ravan.orchestrix.definition.service;

import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.definition.dag.DagValidator;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.definition.dsl.ConditionEvaluator;
import com.ravan.orchestrix.definition.entity.WorkflowVersion;
import com.ravan.orchestrix.definition.repository.WorkflowVersionRepository;
import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import com.ravan.orchestrix.workflow.entity.WorkflowStatus;
import com.ravan.orchestrix.workflow.repository.WorkflowDefinitionRepository;
import com.ravan.orchestrix.workflow.service.WorkflowDefinitionService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowVersionService {

    private final WorkflowVersionRepository workflowVersionRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowDefinitionService workflowDefinitionService;
    private final DagValidator dagValidator;
    private final ConditionEvaluator conditionEvaluator;
    private final AuditService auditService;
    private final EventPublisherService eventPublisherService;

    public WorkflowVersionService(WorkflowVersionRepository workflowVersionRepository,
                                   WorkflowDefinitionRepository workflowDefinitionRepository,
                                   WorkflowDefinitionService workflowDefinitionService,
                                   DagValidator dagValidator, ConditionEvaluator conditionEvaluator,
                                   AuditService auditService, EventPublisherService eventPublisherService) {
        this.workflowVersionRepository = workflowVersionRepository;
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.workflowDefinitionService = workflowDefinitionService;
        this.dagValidator = dagValidator;
        this.conditionEvaluator = conditionEvaluator;
        this.auditService = auditService;
        this.eventPublisherService = eventPublisherService;
    }

    @Transactional
    public WorkflowVersion publish(UUID tenantId, UUID actingUserId, UUID workflowDefinitionId) {
        WorkflowDefinition definition = workflowDefinitionRepository.findByIdAndTenantId(workflowDefinitionId, tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow definition not found: " + workflowDefinitionId));
        if (definition.getStatus() == WorkflowStatus.ARCHIVED) {
            throw new ConflictException("Cannot publish an archived workflow definition.");
        }
        GraphDefinitionDto graph = workflowDefinitionService.parseGraph(definition.getDraftGraph());
        List<String> topoOrder = dagValidator.validateAndTopologicallySort(graph);
        graph.tasks().forEach(t -> conditionEvaluator.validateSyntax(t.condition()));

        int nextVersion = definition.getCurrentVersion() == null ? 1 : definition.getCurrentVersion() + 1;

        WorkflowVersion version = new WorkflowVersion();
        version.setTenantId(tenantId);
        version.setWorkflowDefinitionId(definition.getId());
        version.setVersionNumber(nextVersion);
        version.setGraphDefinition(definition.getDraftGraph());
        version.setInputSchema(definition.getDraftInputSchema());
        version.setCreatedBy(actingUserId);
        version = workflowVersionRepository.save(version);

        definition.setStatus(WorkflowStatus.PUBLISHED);
        definition.setCurrentVersion(nextVersion);
        workflowDefinitionRepository.save(definition);

        auditService.record(tenantId, actingUserId, ActorType.USER, "WORKFLOW_PUBLISHED", "WorkflowVersion",
                version.getId(), Map.of("versionNumber", nextVersion, "topologicalOrder", topoOrder));

        eventPublisherService.publish(tenantId, version.getId(), OrchestrixEventType.WORKFLOW_PUBLISHED, null, null,
                Map.of("workflowDefinitionId", definition.getId().toString(), "versionNumber", nextVersion,
                        "workflowKey", definition.getKey()));

        return version;
    }

    @Transactional(readOnly = true)
    public WorkflowVersion getVersion(UUID tenantId, UUID workflowDefinitionId, int versionNumber) {
        return workflowVersionRepository.findByWorkflowDefinitionIdAndVersionNumberAndTenantId(
                        workflowDefinitionId, versionNumber, tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow version not found: " + versionNumber));
    }

    @Transactional(readOnly = true)
    public WorkflowVersion getById(UUID tenantId, UUID id) {
        return workflowVersionRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow version not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<WorkflowVersion> listVersions(UUID tenantId, UUID workflowDefinitionId) {
        return workflowVersionRepository.findByWorkflowDefinitionIdAndTenantIdOrderByVersionNumberDesc(
                workflowDefinitionId, tenantId);
    }
}
