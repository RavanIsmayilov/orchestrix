package com.ravan.orchestrix.scheduler.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.scheduler.dto.CreateScheduleRequest;
import com.ravan.orchestrix.scheduler.dto.ScheduleResponse;
import com.ravan.orchestrix.scheduler.entity.Schedule;
import com.ravan.orchestrix.scheduler.service.ScheduleService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/schedules")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse create(@Valid @RequestBody CreateScheduleRequest request) {
        return toResponse(scheduleService.create(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public Page<ScheduleResponse> list(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return scheduleService.list(CurrentPrincipal.tenantId(),
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"))).map(this::toResponse);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public ScheduleResponse get(@PathVariable UUID id) {
        return toResponse(scheduleService.getById(CurrentPrincipal.tenantId(), id));
    }

    @PostMapping("/{id}/pause")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ScheduleResponse pause(@PathVariable UUID id) {
        return toResponse(scheduleService.pause(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), id));
    }

    @PostMapping("/{id}/resume")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ScheduleResponse resume(@PathVariable UUID id) {
        return toResponse(scheduleService.resume(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), id));
    }

    private ScheduleResponse toResponse(Schedule s) {
        return new ScheduleResponse(s.getId(), s.getTenantId(), s.getWorkflowDefinitionId(), s.getName(),
                s.getScheduleType().name(), s.getCronExpression(), s.getOneTimeAt(), s.getTimezone(),
                s.getMisfirePolicy().name(), s.getStatus().name(), s.getInput(), s.getNextFireAt(), s.getLastFiredAt());
    }
}
