package com.ravan.orchestrix.execution.service;

import com.ravan.orchestrix.common.entity.BaseEntity;
import com.ravan.orchestrix.deadletter.dto.DeadLetterResponse;
import com.ravan.orchestrix.definition.entity.WorkflowVersion;
import com.ravan.orchestrix.definition.repository.WorkflowVersionRepository;
import com.ravan.orchestrix.execution.dto.ExecutionDetailResponse;
import com.ravan.orchestrix.execution.dto.ExecutionSummaryResponse;
import com.ravan.orchestrix.execution.dto.TaskAttemptResponse;
import com.ravan.orchestrix.execution.dto.TaskRunResponse;
import com.ravan.orchestrix.execution.entity.TaskAttempt;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import com.ravan.orchestrix.execution.mapper.ExecutionMapper;
import com.ravan.orchestrix.execution.repository.TaskAttemptRepository;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.execution.repository.WorkflowExecutionRepository;
import com.ravan.orchestrix.worker.entity.Worker;
import com.ravan.orchestrix.worker.repository.WorkerRepository;
import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import com.ravan.orchestrix.workflow.repository.WorkflowDefinitionRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutionOverviewService {

    private final ExecutionService executions;
    private final WorkflowExecutionRepository executionRepository;
    private final TaskExecutionRepository tasks;
    private final TaskAttemptRepository attempts;
    private final WorkflowDefinitionRepository definitions;
    private final WorkflowVersionRepository versions;
    private final WorkerRepository workers;
    private final ExecutionMapper mapper;

    public ExecutionOverviewService(ExecutionService executions, WorkflowExecutionRepository executionRepository,
                                    TaskExecutionRepository tasks,
                                    TaskAttemptRepository attempts, WorkflowDefinitionRepository definitions,
                                    WorkflowVersionRepository versions, WorkerRepository workers,
                                    ExecutionMapper mapper) {
        this.executions = executions;
        this.executionRepository = executionRepository;
        this.tasks = tasks;
        this.attempts = attempts;
        this.definitions = definitions;
        this.versions = versions;
        this.workers = workers;
        this.mapper = mapper;
    }

    public Page<ExecutionSummaryResponse> list(UUID tenantId, UUID workflowId, WorkflowExecutionStatus status,
                                               Pageable pageable) {
        return summarize(executions.list(tenantId, workflowId, status, pageable));
    }

    public Page<DeadLetterResponse> openDeadLetters(UUID tenantId, Pageable pageable) {
        Page<TaskExecution> page = tasks.findOpenDeadLetters(tenantId, pageable);
        List<WorkflowExecution> affected = executionRepository.findAllById(
                page.stream().map(TaskExecution::getWorkflowExecutionId).collect(Collectors.toSet()));
        Map<UUID, ExecutionSummaryResponse> summaries = summarize(new PageImpl<>(affected)).stream()
                .collect(Collectors.toMap(ExecutionSummaryResponse::id, Function.identity()));
        return page.map(task -> new DeadLetterResponse(mapper.toResponse(task),
                summaries.get(task.getWorkflowExecutionId())));
    }

    private Page<ExecutionSummaryResponse> summarize(Page<WorkflowExecution> page) {
        var definitionsById = byId(definitions, page.stream().map(WorkflowExecution::getWorkflowDefinitionId).collect(Collectors.toSet()));
        var versionsById = byId(versions, page.stream().map(WorkflowExecution::getWorkflowVersionId).collect(Collectors.toSet()));
        return page.map(execution -> summarize(execution,
                definitionsById.get(execution.getWorkflowDefinitionId()),
                versionsById.get(execution.getWorkflowVersionId())));
    }

    public ExecutionDetailResponse get(UUID tenantId, UUID executionId) {
        WorkflowExecution execution = executions.getById(tenantId, executionId);
        WorkflowDefinition definition = definitions.findById(execution.getWorkflowDefinitionId()).orElseThrow();
        WorkflowVersion version = versions.findById(execution.getWorkflowVersionId()).orElseThrow();
        return new ExecutionDetailResponse(summarize(execution, definition, version), execution.getInput(),
                execution.getOutput(), execution.getError(), execution.getDeadlineAt(), version.getGraphDefinition(),
                taskRuns(executionId));
    }

    private List<TaskRunResponse> taskRuns(UUID executionId) {
        List<TaskExecution> executionTasks = tasks.findByWorkflowExecutionId(executionId);
        List<TaskAttempt> allAttempts = attempts.findByTaskExecutionIdInOrderByAttempt(
                executionTasks.stream().map(TaskExecution::getId).toList());
        Map<UUID, Worker> workersById = byId(workers, allAttempts.stream().map(TaskAttempt::getWorkerId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<UUID, List<TaskAttemptResponse>> attemptsByTask = allAttempts.stream().collect(Collectors.groupingBy(
                TaskAttempt::getTaskExecutionId,
                Collectors.mapping(attempt -> describe(attempt, workersById), Collectors.toList())));
        return executionTasks.stream()
                .map(task -> new TaskRunResponse(mapper.toResponse(task),
                        attemptsByTask.getOrDefault(task.getId(), List.of())))
                .toList();
    }

    private TaskAttemptResponse describe(TaskAttempt attempt, Map<UUID, Worker> workersById) {
        Worker worker = workersById.get(attempt.getWorkerId());
        return new TaskAttemptResponse(attempt.getAttempt(), attempt.getStatus().name(),
                worker == null ? null : worker.getName(), attempt.getError(), attempt.getStartedAt(),
                attempt.getFinishedAt());
    }

    private ExecutionSummaryResponse summarize(WorkflowExecution execution, WorkflowDefinition definition,
                                               WorkflowVersion version) {
        return new ExecutionSummaryResponse(execution.getId(), definition.getId(), definition.getName(),
                version.getVersionNumber(), execution.getStatus().name(), execution.getCreatedAt(),
                execution.getStartedAt(), execution.getCompletedAt());
    }

    private <T extends BaseEntity> Map<UUID, T> byId(JpaRepository<T, UUID> repository, Collection<UUID> ids) {
        return repository.findAllById(ids).stream().collect(Collectors.toMap(BaseEntity::getId, Function.identity()));
    }
}
