package com.ravan.orchestrix.task.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.deadletter.dto.SkipTaskRequest;
import com.ravan.orchestrix.execution.dto.TaskExecutionResponse;
import com.ravan.orchestrix.execution.mapper.ExecutionMapper;
import com.ravan.orchestrix.execution.service.TaskOperatorService;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks/{taskId}")
@PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
public class TaskOperatorController {

    private final TaskOperatorService operator;
    private final ExecutionMapper mapper;

    public TaskOperatorController(TaskOperatorService operator, ExecutionMapper mapper) {
        this.operator = operator;
        this.mapper = mapper;
    }

    @PostMapping("/retry")
    public TaskExecutionResponse retry(@PathVariable UUID taskId) {
        return mapper.toResponse(operator.retry(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), taskId));
    }

    @PostMapping("/skip")
    public TaskExecutionResponse skip(@PathVariable UUID taskId, @RequestBody(required = false) SkipTaskRequest request) {
        return mapper.toResponse(operator.skip(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), taskId,
                request == null ? null : request.resolution()));
    }
}
