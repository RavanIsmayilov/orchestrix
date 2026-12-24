package com.ravan.orchestrix.execution.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.execution.dto.ExecutionDetailResponse;
import com.ravan.orchestrix.execution.dto.ExecutionSummaryResponse;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.service.ExecutionOverviewService;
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
@RequestMapping("/api/v1/executions")
@PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
public class ExecutionOverviewController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ExecutionOverviewService overview;

    public ExecutionOverviewController(ExecutionOverviewService overview) {
        this.overview = overview;
    }

    @GetMapping
    public Page<ExecutionSummaryResponse> list(@RequestParam(required = false) UUID workflowId,
                                               @RequestParam(required = false) WorkflowExecutionStatus status,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return overview.list(CurrentPrincipal.tenantId(), workflowId, status,
                PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/{executionId}")
    public ExecutionDetailResponse get(@PathVariable UUID executionId) {
        return overview.get(CurrentPrincipal.tenantId(), executionId);
    }
}
