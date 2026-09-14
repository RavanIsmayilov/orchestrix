package com.ravan.orchestrix.execution.controller;

import com.ravan.orchestrix.common.exception.ValidationException;
import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.common.web.CorrelationIdFilter;
import com.ravan.orchestrix.execution.dto.CreateExecutionRequest;
import com.ravan.orchestrix.execution.dto.TaskExecutionResponse;
import com.ravan.orchestrix.execution.dto.WorkflowExecutionResponse;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.mapper.ExecutionMapper;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.service.ExecutionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflows/{workflowId}/executions")
public class ExecutionController {

    private final ExecutionService executionService;
    private final ExecutionMapper executionMapper;
    private final TaskExecutionRepository taskExecutionRepository;

    public ExecutionController(ExecutionService executionService, ExecutionMapper executionMapper,
                                TaskExecutionRepository taskExecutionRepository) {
        this.executionService = executionService;
        this.executionMapper = executionMapper;
        this.taskExecutionRepository = taskExecutionRepository;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowExecutionResponse create(@PathVariable UUID workflowId,
                                             @RequestHeader("Idempotency-Key") String idempotencyKey,
                                             @RequestBody CreateExecutionRequest request,
                                             HttpServletRequest httpRequest) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ValidationException("Idempotency-Key header is required.");
        }
        String correlationId = httpRequest.getHeader(CorrelationIdFilter.HEADER);
        var execution = executionService.createExecution(CurrentPrincipal.tenantId(), workflowId, idempotencyKey,
                request.input(), correlationId);
        return executionMapper.toResponse(execution);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public Page<WorkflowExecutionResponse> list(@PathVariable UUID workflowId,
                                                 @RequestParam(required = false) WorkflowExecutionStatus status,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        Page<com.ravan.orchestrix.execution.entity.WorkflowExecution> result = executionService.list(
                CurrentPrincipal.tenantId(), workflowId, status,
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return result.map(executionMapper::toResponse);
    }

    @GetMapping("/{executionId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public WorkflowExecutionResponse get(@PathVariable UUID workflowId, @PathVariable UUID executionId) {
        return executionMapper.toResponse(executionService.getById(CurrentPrincipal.tenantId(), executionId));
    }

    @GetMapping("/{executionId}/tasks")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public java.util.List<TaskExecutionResponse> tasks(@PathVariable UUID workflowId, @PathVariable UUID executionId) {
        executionService.getById(CurrentPrincipal.tenantId(), executionId);
        return taskExecutionRepository.findByWorkflowExecutionId(executionId).stream()
                .map(executionMapper::toResponse).toList();
    }

    @PostMapping("/{executionId}/cancel")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public WorkflowExecutionResponse cancel(@PathVariable UUID workflowId, @PathVariable UUID executionId) {
        return executionMapper.toResponse(executionService.cancel(CurrentPrincipal.tenantId(), executionId));
    }
}
