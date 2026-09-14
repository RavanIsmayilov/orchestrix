package com.ravan.orchestrix.workflow.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.workflow.dto.CreateWorkflowRequest;
import com.ravan.orchestrix.workflow.dto.UpdateDraftRequest;
import com.ravan.orchestrix.workflow.dto.WorkflowResponse;
import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import com.ravan.orchestrix.workflow.mapper.WorkflowMapper;
import com.ravan.orchestrix.workflow.service.WorkflowDefinitionService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflows")
public class WorkflowController {

    private final WorkflowDefinitionService workflowDefinitionService;
    private final WorkflowMapper workflowMapper;

    public WorkflowController(WorkflowDefinitionService workflowDefinitionService, WorkflowMapper workflowMapper) {
        this.workflowDefinitionService = workflowDefinitionService;
        this.workflowMapper = workflowMapper;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowResponse create(@Valid @RequestBody CreateWorkflowRequest request) {
        WorkflowDefinition definition = workflowDefinitionService.create(CurrentPrincipal.tenantId(),
                CurrentPrincipal.userId(), request.name(), request.key(), request.description(),
                request.concurrencyLimit(), request.defaultTimeoutSeconds(), request.graph(), request.inputSchema());
        return workflowMapper.toResponse(definition);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public Page<WorkflowResponse> list(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        Page<WorkflowDefinition> result = workflowDefinitionService.list(CurrentPrincipal.tenantId(),
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return result.map(workflowMapper::toResponse);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public WorkflowResponse get(@PathVariable UUID id) {
        return workflowMapper.toResponse(workflowDefinitionService.getById(CurrentPrincipal.tenantId(), id));
    }

    @PutMapping("/{id}/draft")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER')")
    public WorkflowResponse updateDraft(@PathVariable UUID id, @Valid @RequestBody UpdateDraftRequest request) {
        WorkflowDefinition definition = workflowDefinitionService.updateDraft(CurrentPrincipal.tenantId(),
                CurrentPrincipal.userId(), id, request.name(), request.description(), request.concurrencyLimit(),
                request.defaultTimeoutSeconds(), request.graph(), request.inputSchema());
        return workflowMapper.toResponse(definition);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER')")
    public WorkflowResponse archive(@PathVariable UUID id) {
        return workflowMapper.toResponse(workflowDefinitionService.archive(CurrentPrincipal.tenantId(),
                CurrentPrincipal.userId(), id));
    }
}
