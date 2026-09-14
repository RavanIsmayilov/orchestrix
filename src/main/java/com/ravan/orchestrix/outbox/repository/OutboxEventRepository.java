package com.ravan.orchestrix.outbox.repository;

import com.ravan.orchestrix.outbox.entity.OutboxEvent;
import com.ravan.orchestrix.outbox.entity.OutboxStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    @Query(value = "select * from outbox_events where status = 'PENDING' order by occurred_at asc " +
            "limit :batchSize for update skip locked", nativeQuery = true)
    List<OutboxEvent> lockBatchForRelay(@Param("batchSize") int batchSize);

    long countByStatus(OutboxStatus status);
}
