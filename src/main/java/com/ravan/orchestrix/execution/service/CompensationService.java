package com.ravan.orchestrix.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ravan.orchestrix.definition.dag.DagValidator;
import com.ravan.orchestrix.definition.dag.GraphAccessor;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.definition.dto.TaskDefinitionDto;
import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.execution.state.WorkflowStateMachine;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompensationService {

    private final TaskExecutionRepository taskExecutionRepository;
    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final GraphAccessor graphAccessor;
    private final DagValidator dagValidator;
    private final ExecutionContextBuilder contextBuilder;
    private final TaskInputResolver taskInputResolver;
    private final WorkflowStateMachine workflowStateMachine;
    private final EventPublisherService eventPublisherService;

    public CompensationService(TaskExecutionRepository taskExecutionRepository,
                                WorkflowExecutionRepository workflowExecutionRepository, GraphAccessor graphAccessor,
                                DagValidator dagValidator, ExecutionContextBuilder contextBuilder,
                                TaskInputResolver taskInputResolver, WorkflowStateMachine workflowStateMachine,
                                EventPublisherService eventPublisherService) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.graphAccessor = graphAccessor;
        this.dagValidator = dagValidator;
        this.contextBuilder = contextBuilder;
        this.taskInputResolver = taskInputResolver;
        this.workflowStateMachine = workflowStateMachine;
        this.eventPublisherService = eventPublisherService;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void startCompensation(WorkflowExecution execution, GraphDefinitionDto graph, List<TaskExecution> originalTasks) {
        workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.COMPENSATING);
        execution.setStatus(WorkflowExecutionStatus.COMPENSATING);
        workflowExecutionRepository.save(execution);

        Map<String, TaskDefinitionDto> byKey = graphAccessor.byKey(graph);
        List<String> topoOrder = dagValidator.validateAndTopologicallySort(graph);
        List<String> reverseOrder = new java.util.ArrayList<>(topoOrder);
        Collections.reverse(reverseOrder);

        Map<String, TaskExecution> taskByKey = originalTasks.stream()
                .collect(java.util.stream.Collectors.toMap(TaskExecution::getTaskKey, t -> t));
        JsonNode context = contextBuilder.build(execution, originalTasks);

        int created = 0;
        for (String taskKey : reverseOrder) {
            TaskExecution original = taskByKey.get(taskKey);
            TaskDefinitionDto def = byKey.get(taskKey);
            if (original == null || def == null || original.getStatus() != TaskExecutionStatus.SUCCEEDED
                    || def.compensationTaskKey() == null) {
                continue;
            }
            TaskDefinitionDto compDef = byKey.get(def.compensationTaskKey());
            if (compDef == null) {
                continue;
            }
            TaskExecution compTask = new TaskExecution();
            compTask.setTenantId(execution.getTenantId());
            compTask.setWorkflowExecutionId(execution.getId());
            compTask.setTaskKey(def.compensationTaskKey() + ":" + taskKey);
            compTask.setTaskType(compDef.taskType());
            compTask.setQueueName(compDef.queue());
            compTask.setPriority(compDef.priorityOrDefault());
            compTask.setTimeoutSeconds(compDef.timeoutSeconds());
            compTask.setCompensation(true);
            compTask.setStatus(TaskExecutionStatus.READY);
            compTask.setAvailableAt(Instant.now());
            compTask.setInput(taskInputResolver.resolve(compDef.inputMapping(), context));
            taskExecutionRepository.save(compTask);
            created++;

            eventPublisherService.publish(execution.getTenantId(), compTask.getId(), OrchestrixEventType.TASK_READY,
                    null, null, Map.of("taskKey", compTask.getTaskKey(), "compensationFor", taskKey));
        }

        eventPublisherService.publish(execution.getTenantId(), execution.getId(), OrchestrixEventType.COMPENSATION_STARTED,
                null, null, Map.of("compensationTaskCount", created));

        if (created == 0) {
            finishCompensation(execution);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void checkCompensationCompletion(WorkflowExecution execution) {
        if (execution.getStatus() != WorkflowExecutionStatus.COMPENSATING) {
            return;
        }
        List<TaskExecution> compTasks = taskExecutionRepository.findByWorkflowExecutionId(execution.getId())
                .stream().filter(TaskExecution::isCompensation).toList();
        boolean allTerminal = compTasks.stream().allMatch(t ->
                t.getStatus() == TaskExecutionStatus.SUCCEEDED || t.getStatus() == TaskExecutionStatus.DEAD_LETTERED
                        || t.getStatus() == TaskExecutionStatus.CANCELLED);
        if (allTerminal) {
            finishCompensation(execution);
        }
    }

    private void finishCompensation(WorkflowExecution execution) {
        workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.COMPENSATED);
        execution.setStatus(WorkflowExecutionStatus.COMPENSATED);
        execution.setCompletedAt(Instant.now());
        workflowExecutionRepository.save(execution);
        eventPublisherService.publish(execution.getTenantId(), execution.getId(), OrchestrixEventType.COMPENSATION_COMPLETED,
                null, null, Map.of());
    }
}
