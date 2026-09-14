package com.ravan.orchestrix.definition.controller;

import com.ravan.orchestrix.common.exception.ValidationException;
import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.definition.dag.DagValidator;
import com.ravan.orchestrix.definition.dto.DagValidationResponse;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.definition.dto.WorkflowVersionResponse;
import com.ravan.orchestrix.definition.mapper.WorkflowVersionMapper;
import com.ravan.orchestrix.definition.service.WorkflowVersionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflows/{workflowId}/versions")
public class WorkflowVersionController {

    private final WorkflowVersionService workflowVersionService;
    private final WorkflowVersionMapper workflowVersionMapper;
    private final DagValidator dagValidator;

    public WorkflowVersionController(WorkflowVersionService workflowVersionService,
                                      WorkflowVersionMapper workflowVersionMapper, DagValidator dagValidator) {
        this.workflowVersionService = workflowVersionService;
        this.workflowVersionMapper = workflowVersionMapper;
        this.dagValidator = dagValidator;
    }

    @PostMapping("/publish")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER')")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowVersionResponse publish(@PathVariable UUID workflowId) {
        return workflowVersionMapper.toResponse(workflowVersionService.publish(CurrentPrincipal.tenantId(),
                CurrentPrincipal.userId(), workflowId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public List<WorkflowVersionResponse> list(@PathVariable UUID workflowId) {
        return workflowVersionService.listVersions(CurrentPrincipal.tenantId(), workflowId).stream()
                .map(workflowVersionMapper::toResponse).toList();
    }

    @GetMapping("/{versionNumber}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public WorkflowVersionResponse get(@PathVariable UUID workflowId, @PathVariable int versionNumber) {
        return workflowVersionMapper.toResponse(
                workflowVersionService.getVersion(CurrentPrincipal.tenantId(), workflowId, versionNumber));
    }

    @PostMapping("/validate")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER')")
    public DagValidationResponse validate(@Valid @RequestBody GraphDefinitionDto graph) {
        try {
            return DagValidationResponse.ok(dagValidator.validateAndTopologicallySort(graph));
        } catch (ValidationException e) {
            return DagValidationResponse.invalid(e.getMessage());
        }
    }
}
