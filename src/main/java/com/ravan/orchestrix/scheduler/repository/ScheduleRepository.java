package com.ravan.orchestrix.scheduler.repository;

import com.ravan.orchestrix.scheduler.entity.Schedule;
import com.ravan.orchestrix.scheduler.entity.ScheduleStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScheduleRepository extends JpaRepository<Schedule, UUID> {

    Optional<Schedule> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<Schedule> findByTenantId(UUID tenantId, Pageable pageable);

    @Query("select s from Schedule s where s.status = 'ACTIVE' and s.nextFireAt <= :now")
    List<Schedule> findDueSchedules(@Param("now") Instant now);
}
