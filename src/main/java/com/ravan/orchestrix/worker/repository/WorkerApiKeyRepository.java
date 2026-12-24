package com.ravan.orchestrix.worker.repository;

import com.ravan.orchestrix.worker.entity.WorkerApiKey;
import java.util.List;
import java.util.Optional;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface WorkerApiKeyRepository extends JpaRepository<WorkerApiKey, UUID> {

    Optional<WorkerApiKey> findByKeyHash(String keyHash);

    List<WorkerApiKey> findByWorkerIdAndTenantId(UUID workerId, UUID tenantId);

    Optional<WorkerApiKey> findByIdAndTenantId(UUID id, UUID tenantId);

    @Modifying
    @Transactional
    @Query("update WorkerApiKey k set k.lastUsedAt = :now where k.id = :id")
    void touch(@Param("id") UUID id, @Param("now") Instant now);
}
