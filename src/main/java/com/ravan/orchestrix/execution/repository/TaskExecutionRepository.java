package com.ravan.orchestrix.execution.repository;

import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskExecutionRepository extends JpaRepository<TaskExecution, UUID> {

    List<TaskExecution> findByWorkflowExecutionId(UUID workflowExecutionId);

    Optional<TaskExecution> findByWorkflowExecutionIdAndTaskKey(UUID workflowExecutionId, String taskKey);

    Optional<TaskExecution> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<TaskExecution> findByTenantIdAndWorkflowExecutionId(UUID tenantId, UUID workflowExecutionId, Pageable pageable);

    Page<TaskExecution> findByTenantIdAndStatus(UUID tenantId, TaskExecutionStatus status, Pageable pageable);

    @Query("""
            select t from TaskExecution t join WorkflowExecution e on e.id = t.workflowExecutionId
            where t.tenantId = :tenantId and t.status = 'DEAD_LETTERED'
              and ((t.compensation = false and e.status in ('RUNNING', 'FAILED'))
                or (t.compensation = true and e.status = 'COMPENSATING'))
            """)
    Page<TaskExecution> findOpenDeadLetters(@Param("tenantId") UUID tenantId, Pageable pageable);

    @Query("""
            select count(t) from TaskExecution t join WorkflowExecution e on e.id = t.workflowExecutionId
            where t.tenantId = :tenantId and t.status = 'DEAD_LETTERED'
              and ((t.compensation = false and e.status in ('RUNNING', 'FAILED'))
                or (t.compensation = true and e.status = 'COMPENSATING'))
            """)
    long countOpenDeadLetters(@Param("tenantId") UUID tenantId);

    long countByStatus(TaskExecutionStatus status);

    long countByTenantIdAndStatus(UUID tenantId, TaskExecutionStatus status);

    @Query(value = "select * from task_executions where tenant_id = :tenantId and status = 'READY' " +
            "and queue_name in (:queues) and available_at <= :now order by priority desc, available_at asc " +
            "limit :limit for update skip locked", nativeQuery = true)
    List<TaskExecution> claimCandidates(@Param("tenantId") UUID tenantId, @Param("queues") List<String> queues,
                                         @Param("now") Instant now, @Param("limit") int limit);

    @Query("select t from TaskExecution t where t.status = 'LEASED' and t.leaseExpiresAt < :now")
    List<TaskExecution> findExpiredLeases(@Param("now") Instant now);

    @Query("select t from TaskExecution t where t.status = 'RUNNING' and t.leaseExpiresAt < :now")
    List<TaskExecution> findExpiredRunningLeases(@Param("now") Instant now);

    @Query("select t from TaskExecution t where t.status = 'RETRY_WAIT' and t.availableAt <= :now")
    List<TaskExecution> findDueRetries(@Param("now") Instant now);
}
