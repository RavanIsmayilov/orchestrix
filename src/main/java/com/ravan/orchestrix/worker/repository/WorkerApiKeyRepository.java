package com.ravan.orchestrix.worker.repository;

import com.ravan.orchestrix.worker.entity.WorkerApiKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkerApiKeyRepository extends JpaRepository<WorkerApiKey, UUID> {

    Optional<WorkerApiKey> findByKeyHash(String keyHash);

    List<WorkerApiKey> findByWorkerIdAndTenantId(UUID workerId, UUID tenantId);

    Optional<WorkerApiKey> findByIdAndTenantId(UUID id, UUID tenantId);
}
