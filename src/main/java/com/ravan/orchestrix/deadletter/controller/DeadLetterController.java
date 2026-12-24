package com.ravan.orchestrix.deadletter.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.deadletter.dto.DeadLetterResponse;
import com.ravan.orchestrix.deadletter.dto.SkipTaskRequest;
import com.ravan.orchestrix.execution.dto.TaskExecutionResponse;
import com.ravan.orchestrix.execution.mapper.ExecutionMapper;
import com.ravan.orchestrix.execution.service.ExecutionOverviewService;
import com.ravan.orchestrix.execution.service.TaskOperatorService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dead-letter")
public class DeadLetterController {

    private final ExecutionOverviewService overview;
    private final ExecutionMapper executionMapper;
    private final TaskOperatorService taskOperatorService;

    public DeadLetterController(ExecutionOverviewService overview, ExecutionMapper executionMapper,
                                 TaskOperatorService taskOperatorService) {
        this.overview = overview;
        this.executionMapper = executionMapper;
        this.taskOperatorService = taskOperatorService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public Page<DeadLetterResponse> list(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        return overview.openDeadLetters(CurrentPrincipal.tenantId(), pageable);
    }

    @PostMapping("/{taskId}/retry")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public TaskExecutionResponse retry(@PathVariable UUID taskId) {
        return executionMapper.toResponse(taskOperatorService.retry(CurrentPrincipal.tenantId(),
                CurrentPrincipal.userId(), taskId));
    }

    @PostMapping("/{taskId}/skip")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public TaskExecutionResponse skip(@PathVariable UUID taskId, @RequestBody(required = false) SkipTaskRequest request) {
        String resolution = request == null ? null : request.resolution();
        return executionMapper.toResponse(taskOperatorService.skip(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(),
                taskId, resolution));
    }
}
