package com.ravan.orchestrix.task.controller;

import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.execution.dto.TaskExecutionResponse;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.mapper.ExecutionMapper;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskInspectionController {

    private final TaskExecutionRepository taskExecutionRepository;
    private final ExecutionMapper executionMapper;

    public TaskInspectionController(TaskExecutionRepository taskExecutionRepository, ExecutionMapper executionMapper) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.executionMapper = executionMapper;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public TaskExecutionResponse get(@PathVariable UUID id) {
        var task = taskExecutionRepository.findByIdAndTenantId(id, CurrentPrincipal.tenantId())
                .orElseThrow(() -> new NotFoundException("Task execution not found: " + id));
        return executionMapper.toResponse(task);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public Page<TaskExecutionResponse> list(@RequestParam(required = false) TaskExecutionStatus status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        TaskExecutionStatus effective = status == null ? TaskExecutionStatus.RUNNING : status;
        return taskExecutionRepository.findByTenantIdAndStatus(CurrentPrincipal.tenantId(), effective, pageable)
                .map(executionMapper::toResponse);
    }
}
