package com.ravan.orchestrix.scheduler.service;

import com.ravan.orchestrix.metrics.OrchestrixMetrics;
import com.ravan.orchestrix.scheduler.entity.Schedule;
import com.ravan.orchestrix.scheduler.repository.ScheduleRepository;
import java.time.Instant;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchedulerTickService {

    private static final Logger log = LoggerFactory.getLogger(SchedulerTickService.class);

    private final ScheduleRepository scheduleRepository;
    private final ScheduleOccurrenceProcessor scheduleOccurrenceProcessor;
    private final OrchestrixMetrics metrics;

    public SchedulerTickService(ScheduleRepository scheduleRepository, ScheduleOccurrenceProcessor scheduleOccurrenceProcessor,
                                 OrchestrixMetrics metrics) {
        this.scheduleRepository = scheduleRepository;
        this.scheduleOccurrenceProcessor = scheduleOccurrenceProcessor;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "${orchestrix.scheduler.tick-interval-ms:5000}")
    @SchedulerLock(name = "orchestrix-scheduler-tick", lockAtLeastFor = "PT1S", lockAtMostFor = "PT30S")
    @Transactional(readOnly = true)
    public void tick() {
        metrics.schedulerTick();
        Instant now = Instant.now();
        for (Schedule schedule : scheduleRepository.findDueSchedules(now)) {
            try {
                scheduleOccurrenceProcessor.process(schedule.getId(), now);
            } catch (Exception e) {
                log.error("Failed processing schedule {}", schedule.getId(), e);
            }
        }
    }
}
