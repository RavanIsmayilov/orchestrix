package com.ravan.orchestrix.definition.repository;

import com.ravan.orchestrix.definition.entity.WorkflowVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowVersionRepository extends JpaRepository<WorkflowVersion, UUID> {

    Optional<WorkflowVersion> findByWorkflowDefinitionIdAndVersionNumberAndTenantId(
            UUID workflowDefinitionId, int versionNumber, UUID tenantId);

    List<WorkflowVersion> findByWorkflowDefinitionIdAndTenantIdOrderByVersionNumberDesc(
            UUID workflowDefinitionId, UUID tenantId);

    Optional<WorkflowVersion> findByIdAndTenantId(UUID id, UUID tenantId);
}
