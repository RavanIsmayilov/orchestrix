package com.ravan.orchestrix.execution.service;

import com.ravan.orchestrix.execution.entity.TaskAttempt;
import com.ravan.orchestrix.execution.entity.TaskAttemptStatus;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.repository.TaskAttemptRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Component
@Transactional(propagation = Propagation.MANDATORY)
public class TaskAttemptRecorder {

    private final TaskAttemptRepository attempts;

    public TaskAttemptRecorder(TaskAttemptRepository attempts) {
        this.attempts = attempts;
    }

    public void started(TaskExecution task, UUID workerId) {
        attempts.save(TaskAttempt.start(task, workerId));
    }

    public void finished(TaskExecution task, TaskAttemptStatus outcome) {
        finished(task, outcome, null);
    }

    public void finished(TaskExecution task, TaskAttemptStatus outcome, JsonNode error) {
        attempts.findByTaskExecutionIdAndAttempt(task.getId(), task.getAttempt())
                .filter(attempt -> attempt.getStatus() == TaskAttemptStatus.RUNNING)
                .ifPresent(attempt -> attempt.finish(outcome, error));
    }
}
