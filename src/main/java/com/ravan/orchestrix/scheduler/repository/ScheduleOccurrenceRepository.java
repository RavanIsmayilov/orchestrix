package com.ravan.orchestrix.scheduler.repository;

import com.ravan.orchestrix.scheduler.entity.ScheduleOccurrence;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleOccurrenceRepository extends JpaRepository<ScheduleOccurrence, UUID> {

    Optional<ScheduleOccurrence> findByScheduleIdAndFireTime(UUID scheduleId, Instant fireTime);
}
