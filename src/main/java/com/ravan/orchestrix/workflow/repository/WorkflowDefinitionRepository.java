package com.ravan.orchestrix.workflow.repository;

import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, UUID> {

    Optional<WorkflowDefinition> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<WorkflowDefinition> findByTenantIdAndKey(UUID tenantId, String key);

    boolean existsByTenantIdAndKey(UUID tenantId, String key);

    Page<WorkflowDefinition> findByTenantId(UUID tenantId, Pageable pageable);
}
