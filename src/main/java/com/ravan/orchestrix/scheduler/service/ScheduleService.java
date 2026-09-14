package com.ravan.orchestrix.scheduler.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.exception.ValidationException;
import com.ravan.orchestrix.scheduler.dto.CreateScheduleRequest;
import com.ravan.orchestrix.scheduler.entity.Schedule;
import com.ravan.orchestrix.scheduler.entity.ScheduleStatus;
import com.ravan.orchestrix.scheduler.entity.ScheduleType;
import com.ravan.orchestrix.scheduler.repository.ScheduleRepository;
import com.ravan.orchestrix.workflow.repository.WorkflowDefinitionRepository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final CronCalculator cronCalculator;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public ScheduleService(ScheduleRepository scheduleRepository, WorkflowDefinitionRepository workflowDefinitionRepository,
                            CronCalculator cronCalculator, ObjectMapper objectMapper, AuditService auditService) {
        this.scheduleRepository = scheduleRepository;
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.cronCalculator = cronCalculator;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Transactional
    public Schedule create(UUID tenantId, UUID actingUserId, CreateScheduleRequest request) {
        workflowDefinitionRepository.findByIdAndTenantId(request.workflowDefinitionId(), tenantId)
                .orElseThrow(() -> new NotFoundException("Workflow definition not found: " + request.workflowDefinitionId()));

        Schedule schedule = new Schedule();
        schedule.setTenantId(tenantId);
        schedule.setWorkflowDefinitionId(request.workflowDefinitionId());
        schedule.setName(request.name());
        schedule.setScheduleType(request.scheduleType());
        schedule.setTimezone(request.timezone() == null || request.timezone().isBlank() ? "UTC" : request.timezone());
        schedule.setMisfirePolicy(request.misfirePolicy() == null
                ? com.ravan.orchestrix.scheduler.entity.MisfirePolicy.SKIP : request.misfirePolicy());
        schedule.setCatchUpLimit(request.catchUpLimit() == null ? 5 : request.catchUpLimit());
        schedule.setStatus(ScheduleStatus.ACTIVE);
        if (request.input() != null) {
            schedule.setInput(objectMapper.valueToTree(request.input()));
        }

        if (request.scheduleType() == ScheduleType.CRON) {
            if (request.cronExpression() == null || request.cronExpression().isBlank()) {
                throw new ValidationException("cronExpression is required for CRON schedules.");
            }
            cronCalculator.validate(request.cronExpression());
            schedule.setCronExpression(request.cronExpression());
            schedule.setNextFireAt(cronCalculator.nextFireAfter(request.cronExpression(), schedule.getTimezone(), Instant.now())
                    .orElseThrow(() -> new ValidationException("Cron expression never fires: " + request.cronExpression())));
        } else {
            if (request.oneTimeAt() == null) {
                throw new ValidationException("oneTimeAt is required for ONE_TIME schedules.");
            }
            schedule.setOneTimeAt(request.oneTimeAt());
            schedule.setNextFireAt(request.oneTimeAt());
        }

        schedule = scheduleRepository.save(schedule);
        auditService.record(tenantId, actingUserId, ActorType.USER, "SCHEDULE_CREATED", "Schedule", schedule.getId(),
                Map.of("name", request.name()));
        return schedule;
    }

    @Transactional(readOnly = true)
    public Schedule getById(UUID tenantId, UUID id) {
        return scheduleRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new NotFoundException("Schedule not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Schedule> list(UUID tenantId, Pageable pageable) {
        return scheduleRepository.findByTenantId(tenantId, pageable);
    }

    @Transactional
    public Schedule pause(UUID tenantId, UUID actingUserId, UUID id) {
        Schedule schedule = getById(tenantId, id);
        if (schedule.getStatus() != ScheduleStatus.ACTIVE) {
            throw new ConflictException("Only ACTIVE schedules can be paused.");
        }
        schedule.setStatus(ScheduleStatus.PAUSED);
        schedule = scheduleRepository.save(schedule);
        auditService.record(tenantId, actingUserId, ActorType.USER, "SCHEDULE_PAUSED", "Schedule", schedule.getId(), Map.of());
        return schedule;
    }

    @Transactional
    public Schedule resume(UUID tenantId, UUID actingUserId, UUID id) {
        Schedule schedule = getById(tenantId, id);
        if (schedule.getStatus() != ScheduleStatus.PAUSED) {
            throw new ConflictException("Only PAUSED schedules can be resumed.");
        }
        schedule.setStatus(ScheduleStatus.ACTIVE);
        if (schedule.getScheduleType() == ScheduleType.CRON) {
            schedule.setNextFireAt(cronCalculator.nextFireAfter(schedule.getCronExpression(), schedule.getTimezone(), Instant.now())
                    .orElse(null));
        }
        schedule = scheduleRepository.save(schedule);
        auditService.record(tenantId, actingUserId, ActorType.USER, "SCHEDULE_RESUMED", "Schedule", schedule.getId(), Map.of());
        return schedule;
    }
}
