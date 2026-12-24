package com.ravan.orchestrix.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import com.ravan.orchestrix.definition.dag.GraphAccessor;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.definition.dto.TaskDefinitionDto;
import com.ravan.orchestrix.definition.dsl.ConditionEvaluator;
import com.ravan.orchestrix.event.EventPublisherService;
import com.ravan.orchestrix.event.OrchestrixEventType;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.execution.state.WorkflowStateMachine;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TaskGraphEngine {

    private final TaskExecutionRepository taskExecutionRepository;
    private final WorkflowExecutionRepository workflowExecutionRepository;
    private final GraphAccessor graphAccessor;
    private final ConditionEvaluator conditionEvaluator;
    private final ExecutionContextBuilder contextBuilder;
    private final TaskInputResolver taskInputResolver;
    private final WorkflowStateMachine workflowStateMachine;
    private final EventPublisherService eventPublisherService;
    private final CompensationService compensationService;
    private final OrchestrixMetrics metrics;
    private final ObjectMapper objectMapper;

    private static final Set<TaskExecutionStatus> FAILURE_TERMINAL = Set.of(
            TaskExecutionStatus.DEAD_LETTERED, TaskExecutionStatus.CANCELLED, TaskExecutionStatus.TIMED_OUT);

    public TaskGraphEngine(TaskExecutionRepository taskExecutionRepository,
                            WorkflowExecutionRepository workflowExecutionRepository, GraphAccessor graphAccessor,
                            ConditionEvaluator conditionEvaluator, ExecutionContextBuilder contextBuilder,
                            TaskInputResolver taskInputResolver, WorkflowStateMachine workflowStateMachine,
                            EventPublisherService eventPublisherService, CompensationService compensationService,
                            OrchestrixMetrics metrics, ObjectMapper objectMapper) {
        this.taskExecutionRepository = taskExecutionRepository;
        this.workflowExecutionRepository = workflowExecutionRepository;
        this.graphAccessor = graphAccessor;
        this.conditionEvaluator = conditionEvaluator;
        this.contextBuilder = contextBuilder;
        this.taskInputResolver = taskInputResolver;
        this.workflowStateMachine = workflowStateMachine;
        this.eventPublisherService = eventPublisherService;
        this.compensationService = compensationService;
        this.metrics = metrics;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void bootstrap(WorkflowExecution execution, JsonNode graphDefinition) {
        GraphDefinitionDto graph = graphAccessor.parse(graphDefinition);
        Instant now = Instant.now();

        Set<String> compensationOnlyKeys = graph.tasks().stream()
                .map(TaskDefinitionDto::compensationTaskKey)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());

        for (TaskDefinitionDto def : graph.tasks()) {
            if (compensationOnlyKeys.contains(def.taskKey())) {
                continue;
            }
            TaskExecution task = new TaskExecution();
            task.setTenantId(execution.getTenantId());
            task.setWorkflowExecutionId(execution.getId());
            task.setTaskKey(def.taskKey());
            task.setTaskType(def.taskType());
            task.setQueueName(def.queue());
            task.setPriority(def.priorityOrDefault());
            task.setTimeoutSeconds(def.timeoutSeconds());
            task.setStatus(def.dependsOnOrEmpty().isEmpty() ? TaskExecutionStatus.BLOCKED : TaskExecutionStatus.BLOCKED);
            taskExecutionRepository.save(task);
        }
        advance(execution, graph);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void advance(WorkflowExecution execution, JsonNode graphDefinition) {
        advance(execution, graphAccessor.parse(graphDefinition));
    }

    private void advance(WorkflowExecution execution, GraphDefinitionDto graph) {
        if (execution.getStatus() != WorkflowExecutionStatus.RUNNING
                && execution.getStatus() != WorkflowExecutionStatus.QUEUED) {
            return;
        }
        Map<String, TaskDefinitionDto> byKey = graphAccessor.byKey(graph);
        List<TaskExecution> tasks = taskExecutionRepository.findByWorkflowExecutionId(execution.getId());
        Map<String, TaskExecution> taskByKey = tasks.stream()
                .collect(java.util.stream.Collectors.toMap(TaskExecution::getTaskKey, t -> t));

        boolean changed = true;
        while (changed) {
            changed = false;
            for (TaskExecution task : tasks) {
                if (task.isCompensation() || task.getStatus() != TaskExecutionStatus.BLOCKED) {
                    continue;
                }
                TaskDefinitionDto def = byKey.get(task.getTaskKey());
                List<TaskExecution> deps = def.dependsOnOrEmpty().stream().map(taskByKey::get).toList();

                boolean anyDepFailed = deps.stream().anyMatch(d -> FAILURE_TERMINAL.contains(d.getStatus()));
                if (anyDepFailed) {
                    task.setStatus(TaskExecutionStatus.CANCELLED);
                    task.setCompletedAt(Instant.now());
                    taskExecutionRepository.save(task);
                    changed = true;
                    continue;
                }

                boolean allDepsSucceeded = deps.stream().allMatch(d -> d.getStatus() == TaskExecutionStatus.SUCCEEDED);
                if (!allDepsSucceeded) {
                    continue;
                }

                JsonNode context = contextBuilder.build(execution, tasks);
                boolean conditionPasses = conditionEvaluator.evaluate(def.condition(), context);
                if (!conditionPasses) {
                    task.setStatus(TaskExecutionStatus.SUCCEEDED);
                    ObjectNode skipped = objectMapper.createObjectNode();
                    skipped.put("skipped", true);
                    task.setOutput(skipped);
                    task.setCompletedAt(Instant.now());
                    taskExecutionRepository.save(task);
                    changed = true;
                    continue;
                }

                task.setStatus(TaskExecutionStatus.READY);
                task.setAvailableAt(Instant.now());
                task.setInput(taskInputResolver.resolve(def.inputMapping(), context));
                taskExecutionRepository.save(task);
                eventPublisherService.publish(execution.getTenantId(), task.getId(), OrchestrixEventType.TASK_READY,
                        null, null, Map.of("taskKey", task.getTaskKey(), "workflowExecutionId", execution.getId().toString()));
                changed = true;
            }
        }

        checkCompletion(execution, graph, tasks);
    }

    private void checkCompletion(WorkflowExecution execution, GraphDefinitionDto graph, List<TaskExecution> tasks) {
        List<TaskExecution> originalTasks = tasks.stream().filter(t -> !t.isCompensation()).toList();
        boolean allTerminal = originalTasks.stream().allMatch(t -> t.getStatus() == TaskExecutionStatus.SUCCEEDED
                || FAILURE_TERMINAL.contains(t.getStatus()));
        if (!allTerminal) {
            return;
        }
        boolean anyFailed = originalTasks.stream().anyMatch(t -> FAILURE_TERMINAL.contains(t.getStatus()));
        if (anyFailed) {
            boolean compensationAvailable = originalTasks.stream()
                    .anyMatch(t -> t.getStatus() == TaskExecutionStatus.SUCCEEDED
                            && graphAccessor.byKey(graph).get(t.getTaskKey()).compensationTaskKey() != null);
            if (compensationAvailable) {
                compensationService.startCompensation(execution, graph, originalTasks);
            } else {
                workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.FAILED);
                execution.setStatus(WorkflowExecutionStatus.FAILED);
                execution.setCompletedAt(Instant.now());
                metrics.executionFailed();
                execution.setError("One or more tasks failed terminally.");
                workflowExecutionRepository.save(execution);
                eventPublisherService.publish(execution.getTenantId(), execution.getId(), OrchestrixEventType.EXECUTION_FAILED,
                        null, null, Map.of("reason", "task_failure"));
            }
        } else {
            ObjectNode output = objectMapper.createObjectNode();
            for (TaskExecution t : originalTasks) {
                if (t.getOutput() != null) {
                    output.set(t.getTaskKey(), t.getOutput());
                }
            }
            workflowStateMachine.assertTransition(execution.getStatus(), WorkflowExecutionStatus.SUCCEEDED);
            execution.setStatus(WorkflowExecutionStatus.SUCCEEDED);
            execution.setOutput(output);
            execution.setCompletedAt(Instant.now());
            workflowExecutionRepository.save(execution);
            metrics.executionSucceeded();
            metrics.recordExecutionDuration(Duration.between(execution.getStartedAt(), execution.getCompletedAt()).toMillis());
            eventPublisherService.publish(execution.getTenantId(), execution.getId(), OrchestrixEventType.EXECUTION_SUCCEEDED,
                    null, null, Map.of());
        }
    }
}
