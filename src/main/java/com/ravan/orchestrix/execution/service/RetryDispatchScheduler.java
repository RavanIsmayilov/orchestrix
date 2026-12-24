package com.ravan.orchestrix.execution.service;

import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RetryDispatchScheduler {

    private final TaskExecutionRepository taskExecutionRepository;
    private final EventPublisherService eventPublisherService;

    public RetryDispatchScheduler(TaskExecutionRepository taskExecutionRepository, EventPublisherService eventPublisherService) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.eventPublisherService = eventPublisherService;
    }

    @Scheduled(fixedDelayString = "5000")
    @SchedulerLock(name = "orchestrix-dispatch-due-retries")
    @Transactional
    public void dispatchDueRetries() {
        List<TaskExecution> due = taskExecutionRepository.findDueRetries(Instant.now());
        for (TaskExecution task : due) {
            task.setStatus(TaskExecutionStatus.READY);
            taskExecutionRepository.save(task);
            eventPublisherService.publish(task.getTenantId(), task.getId(), OrchestrixEventType.TASK_READY, null, null,
                    Map.of("taskKey", task.getTaskKey(), "reason", "retry_due", "attempt", task.getAttempt()));
        }
    }
}
