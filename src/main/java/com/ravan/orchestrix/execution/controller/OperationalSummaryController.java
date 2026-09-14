package com.ravan.orchestrix.execution.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.execution.dto.OperationalSummaryResponse;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.outbox.entity.OutboxStatus;
import com.ravan.orchestrix.outbox.repository.OutboxEventRepository;
import com.ravan.orchestrix.worker.entity.WorkerStatus;
import com.ravan.orchestrix.worker.repository.WorkerRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ops/summary")
public class OperationalSummaryController {

    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final WorkerRepository workerRepository;
    private final OutboxEventRepository outboxEventRepository;

    public OperationalSummaryController(WorkflowExecutionRepository workflowExecutionRepository,
                                         TaskExecutionRepository taskExecutionRepository,
                                         WorkerRepository workerRepository, OutboxEventRepository outboxEventRepository) {
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.taskExecutionRepository = taskExecutionRepository;
        this.workerRepository = workerRepository;
        this.outboxEventRepository = outboxEventRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR','VIEWER')")
    public OperationalSummaryResponse summary() {
        var tenantId = CurrentPrincipal.tenantId();
        long onlineWorkers = workerRepository.findByTenantId(tenantId).stream()
                .filter(w -> w.getStatus() == WorkerStatus.ONLINE).count();
        return new OperationalSummaryResponse(
                workflowExecutionRepository.countByTenantIdAndStatus(tenantId, WorkflowExecutionStatus.QUEUED),
                workflowExecutionRepository.countByTenantIdAndStatus(tenantId, WorkflowExecutionStatus.RUNNING),
                workflowExecutionRepository.countByTenantIdAndStatus(tenantId, WorkflowExecutionStatus.SUCCEEDED),
                workflowExecutionRepository.countByTenantIdAndStatus(tenantId, WorkflowExecutionStatus.FAILED),
                taskExecutionRepository.countByTenantIdAndStatus(tenantId, TaskExecutionStatus.READY),
                taskExecutionRepository.countByTenantIdAndStatus(tenantId, TaskExecutionStatus.DEAD_LETTERED),
                taskExecutionRepository.countByTenantIdAndStatus(tenantId, TaskExecutionStatus.RETRY_WAIT),
                onlineWorkers,
                outboxEventRepository.countByStatus(OutboxStatus.PENDING));
    }
}
