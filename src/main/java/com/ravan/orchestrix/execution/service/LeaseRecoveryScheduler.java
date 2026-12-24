package com.ravan.orchestrix.execution.service;

import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.TaskAttemptStatus;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import com.ravan.orchestrix.worker.repository.WorkerRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LeaseRecoveryScheduler {

    private final TaskExecutionRepository taskExecutionRepository;
    private final WorkerRepository workerRepository;
    private final EventPublisherService eventPublisherService;
    private final TaskAttemptRecorder attemptRecorder;
    private final OrchestrixMetrics metrics;

    public LeaseRecoveryScheduler(TaskExecutionRepository taskExecutionRepository, WorkerRepository workerRepository,
                                   EventPublisherService eventPublisherService,
                                   TaskAttemptRecorder attemptRecorder, OrchestrixMetrics metrics) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.workerRepository = workerRepository;
        this.eventPublisherService = eventPublisherService;
        this.attemptRecorder = attemptRecorder;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "10000")
    @SchedulerLock(name = "orchestrix-recover-expired-leases")
    @Transactional
    public void recoverExpiredLeases() {
        Instant now = Instant.now();
        List<TaskExecution> expired = taskExecutionRepository.findExpiredLeases(now);
        expired.addAll(taskExecutionRepository.findExpiredRunningLeases(now));
        for (TaskExecution task : expired) {
            if (task.getLeaseOwner() != null) {
                workerRepository.findById(task.getLeaseOwner()).ifPresent(worker -> {
                    worker.setActiveTaskCount(Math.max(0, worker.getActiveTaskCount() - 1));
                    workerRepository.save(worker);
                });
            }
            attemptRecorder.finished(task, TaskAttemptStatus.LEASE_EXPIRED);
            task.setStatus(TaskExecutionStatus.READY);
            task.setAvailableAt(now);
            task.setLeaseOwner(null);
            task.setLeaseToken(null);
            task.setLeaseExpiresAt(null);
            taskExecutionRepository.save(task);
            metrics.leaseExpired();
            eventPublisherService.publish(task.getTenantId(), task.getId(), OrchestrixEventType.TASK_READY, null, null,
                    Map.of("taskKey", task.getTaskKey(), "reason", "lease_expired"));
        }
    }
}
