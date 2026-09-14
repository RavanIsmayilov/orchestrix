package com.ravan.orchestrix.scheduler.service;

import com.ravan.orchestrix.execution.service.ExecutionService;
import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import com.ravan.orchestrix.scheduler.entity.MisfirePolicy;
import com.ravan.orchestrix.scheduler.entity.Schedule;
import com.ravan.orchestrix.scheduler.entity.ScheduleOccurrence;
import com.ravan.orchestrix.scheduler.entity.ScheduleStatus;
import com.ravan.orchestrix.scheduler.entity.ScheduleType;
import com.ravan.orchestrix.scheduler.repository.ScheduleOccurrenceRepository;
import com.ravan.orchestrix.scheduler.repository.ScheduleRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleOccurrenceProcessor {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleOccurrenceRepository scheduleOccurrenceRepository;
    private final CronCalculator cronCalculator;
    private final ExecutionService executionService;
    private final OrchestrixMetrics metrics;
    private final EntityManager entityManager;

    public ScheduleOccurrenceProcessor(ScheduleRepository scheduleRepository,
                                        ScheduleOccurrenceRepository scheduleOccurrenceRepository,
                                        CronCalculator cronCalculator, ExecutionService executionService,
                                        OrchestrixMetrics metrics, EntityManager entityManager) {
        this.scheduleRepository = scheduleRepository;
        this.scheduleOccurrenceRepository = scheduleOccurrenceRepository;
        this.cronCalculator = cronCalculator;
        this.executionService = executionService;
        this.metrics = metrics;
        this.entityManager = entityManager;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void process(java.util.UUID scheduleId, Instant now) {
        Schedule schedule = scheduleRepository.findById(scheduleId).orElse(null);
        if (schedule == null || schedule.getStatus() != ScheduleStatus.ACTIVE || schedule.getNextFireAt() == null
                || schedule.getNextFireAt().isAfter(now)) {
            return;
        }

        if (schedule.getScheduleType() == ScheduleType.ONE_TIME) {
            fireOccurrence(schedule, schedule.getNextFireAt());
            schedule.setLastFiredAt(schedule.getNextFireAt());
            schedule.setStatus(ScheduleStatus.COMPLETED);
            schedule.setNextFireAt(null);
            scheduleRepository.save(schedule);
            return;
        }

        List<Instant> occurrencesToFire = new ArrayList<>();
        if (schedule.getMisfirePolicy() == MisfirePolicy.CATCH_UP_LIMITED) {
            Instant cursor = schedule.getNextFireAt();
            int limit = schedule.getCatchUpLimit() == null ? 5 : schedule.getCatchUpLimit();
            while (cursor != null && !cursor.isAfter(now) && occurrencesToFire.size() < limit) {
                occurrencesToFire.add(cursor);
                cursor = cronCalculator.nextFireAfter(schedule.getCronExpression(), schedule.getTimezone(), cursor).orElse(null);
            }
            if (occurrencesToFire.size() >= limit && cursor != null && !cursor.isAfter(now)) {
                metrics.schedulerMisfire();
            }
        } else {
            if (schedule.getNextFireAt().isBefore(now.minusSeconds(60))) {
                metrics.schedulerMisfire();
            }
            occurrencesToFire.add(schedule.getNextFireAt());
        }

        for (Instant occurrence : occurrencesToFire) {
            fireOccurrence(schedule, occurrence);
        }
        if (!occurrencesToFire.isEmpty()) {
            schedule.setLastFiredAt(occurrencesToFire.get(occurrencesToFire.size() - 1));
        }
        schedule.setNextFireAt(cronCalculator.nextFireAfter(schedule.getCronExpression(), schedule.getTimezone(), now).orElse(null));
        if (schedule.getNextFireAt() == null) {
            schedule.setStatus(ScheduleStatus.COMPLETED);
        }
        scheduleRepository.save(schedule);
    }

    private void fireOccurrence(Schedule schedule, Instant fireTime) {
        if (scheduleOccurrenceRepository.findByScheduleIdAndFireTime(schedule.getId(), fireTime).isPresent()) {
            return;
        }
        ScheduleOccurrence occurrence = new ScheduleOccurrence();
        occurrence.setScheduleId(schedule.getId());
        occurrence.setFireTime(fireTime);
        occurrence.setCreatedAt(Instant.now());
        try {
            occurrence = scheduleOccurrenceRepository.saveAndFlush(occurrence);
        } catch (DataIntegrityViolationException e) {
            entityManager.clear();
            return;
        }

        String idempotencyKey = "schedule:" + schedule.getId() + ":" + fireTime.toEpochMilli();
        var execution = executionService.createExecution(schedule.getTenantId(), schedule.getWorkflowDefinitionId(),
                idempotencyKey, schedule.getInput(), null);
        occurrence.setWorkflowExecutionId(execution.getId());
        scheduleOccurrenceRepository.save(occurrence);
    }
}
