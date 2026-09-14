package com.ravan.orchestrix.execution.controller;

import com.ravan.orchestrix.common.security.AuthenticatedWorker;
import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.execution.dto.ClaimTasksRequest;
import com.ravan.orchestrix.execution.dto.ClaimedTaskResponse;
import com.ravan.orchestrix.execution.dto.CompleteTaskRequest;
import com.ravan.orchestrix.execution.dto.FailTaskRequest;
import com.ravan.orchestrix.execution.dto.LeaseTokenRequest;
import com.ravan.orchestrix.execution.service.TaskLeaseService;
import com.ravan.orchestrix.worker.service.WorkerService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/worker-protocol")
@PreAuthorize("hasRole('WORKER')")
public class WorkerProtocolController {

    private final TaskLeaseService taskLeaseService;
    private final WorkerService workerService;

    public WorkerProtocolController(TaskLeaseService taskLeaseService, WorkerService workerService) {
        this.taskLeaseService = taskLeaseService;
        this.workerService = workerService;
    }

    @PostMapping("/heartbeat")
    public void heartbeat(@RequestParam(required = false) Integer activeTaskCount) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        workerService.heartbeat(worker.getTenantId(), worker.getWorkerId(), activeTaskCount);
    }

    @PostMapping("/tasks/claim")
    public List<ClaimedTaskResponse> claim(@Valid @RequestBody ClaimTasksRequest request) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        return taskLeaseService.claim(worker.getTenantId(), worker.getWorkerId(), request.queues(), request.maxTasks());
    }

    @PostMapping("/tasks/{taskId}/start")
    public void start(@PathVariable UUID taskId, @Valid @RequestBody LeaseTokenRequest request) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        taskLeaseService.start(worker.getTenantId(), worker.getWorkerId(), taskId, request.leaseToken());
    }

    @PostMapping("/tasks/{taskId}/heartbeat")
    public void taskHeartbeat(@PathVariable UUID taskId, @Valid @RequestBody LeaseTokenRequest request) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        taskLeaseService.heartbeat(worker.getTenantId(), worker.getWorkerId(), taskId, request.leaseToken());
    }

    @PostMapping("/tasks/{taskId}/extend-lease")
    public void extendLease(@PathVariable UUID taskId, @Valid @RequestBody LeaseTokenRequest request,
                             @RequestParam(defaultValue = "60") long extraSeconds) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        taskLeaseService.extendLease(worker.getTenantId(), worker.getWorkerId(), taskId, request.leaseToken(), extraSeconds);
    }

    @PostMapping("/tasks/{taskId}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void complete(@PathVariable UUID taskId, @Valid @RequestBody CompleteTaskRequest request) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        taskLeaseService.complete(worker.getTenantId(), worker.getWorkerId(), taskId, request.leaseToken(),
                request.completionId(), request.output());
    }

    @PostMapping("/tasks/{taskId}/fail")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void fail(@PathVariable UUID taskId, @Valid @RequestBody FailTaskRequest request) {
        AuthenticatedWorker worker = CurrentPrincipal.worker();
        taskLeaseService.fail(worker.getTenantId(), worker.getWorkerId(), taskId, request.leaseToken(),
                request.completionId(), request.errorCode(), request.errorMessage());
    }
}
