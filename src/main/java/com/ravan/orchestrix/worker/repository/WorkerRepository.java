package com.ravan.orchestrix.worker.repository;

import com.ravan.orchestrix.worker.entity.Worker;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkerRepository extends JpaRepository<Worker, UUID> {

    Optional<Worker> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Worker> findByTenantId(UUID tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Worker w where w.id = :id and w.tenantId = :tenantId")
    Optional<Worker> lockForCapacityUpdate(@Param("id") UUID id, @Param("tenantId") UUID tenantId);
}
