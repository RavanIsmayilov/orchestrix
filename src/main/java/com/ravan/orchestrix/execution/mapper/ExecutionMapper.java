package com.ravan.orchestrix.execution.mapper;

import com.ravan.orchestrix.execution.dto.TaskExecutionResponse;
import com.ravan.orchestrix.execution.dto.WorkflowExecutionResponse;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ExecutionMapper {

    default WorkflowExecutionResponse toResponse(WorkflowExecution e) {
        return new WorkflowExecutionResponse(e.getId(), e.getTenantId(), e.getWorkflowDefinitionId(),
                e.getWorkflowVersionId(), e.getIdempotencyKey(), e.getStatus().name(), e.getInput(), e.getOutput(),
                e.getError(), e.getStartedAt(), e.getCompletedAt(), e.getDeadlineAt(), e.getCreatedAt());
    }

    default TaskExecutionResponse toResponse(TaskExecution t) {
        return new TaskExecutionResponse(t.getId(), t.getWorkflowExecutionId(), t.getTaskKey(), t.getTaskType(),
                t.getStatus().name(), t.getAttempt(), t.getPriority(), t.getInput(), t.getOutput(), t.getError(),
                t.isCompensation(), t.getAvailableAt(), t.getStartedAt(), t.getCompletedAt());
    }
}
