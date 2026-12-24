package com.ravan.orchestrix.execution.repository;

import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import com.ravan.orchestrix.execution.entity.WorkflowExecutionStatus;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkflowExecutionRepository extends JpaRepository<WorkflowExecution, UUID> {

    Optional<WorkflowExecution> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<WorkflowExecution> findByTenantIdAndWorkflowDefinitionIdAndIdempotencyKey(
            UUID tenantId, UUID workflowDefinitionId, String idempotencyKey);

    Page<WorkflowExecution> findByTenantId(UUID tenantId, Pageable pageable);

    Page<WorkflowExecution> findByTenantIdAndWorkflowDefinitionId(UUID tenantId, UUID workflowDefinitionId, Pageable pageable);

    Page<WorkflowExecution> findByTenantIdAndWorkflowDefinitionIdAndStatus(UUID tenantId, UUID workflowDefinitionId,
                                                                           WorkflowExecutionStatus status, Pageable pageable);

    Page<WorkflowExecution> findByTenantIdAndStatus(UUID tenantId, WorkflowExecutionStatus status, Pageable pageable);

    /** Two tasks that finish at once must not each miss that the other one is done. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from WorkflowExecution e where e.id = :id")
    Optional<WorkflowExecution> lockById(@Param("id") UUID id);

    List<WorkflowExecution> findByStatus(WorkflowExecutionStatus status);

    long countByTenantIdAndStatus(UUID tenantId, WorkflowExecutionStatus status);

    long countByTenantIdAndWorkflowDefinitionIdAndStatusIn(UUID tenantId, UUID workflowDefinitionId,
                                                            List<WorkflowExecutionStatus> statuses);

    @Query("select e from WorkflowExecution e where e.status = 'RUNNING' and e.deadlineAt is not null and e.deadlineAt < :now")
    List<WorkflowExecution> findTimedOut(@Param("now") java.time.Instant now);
}
