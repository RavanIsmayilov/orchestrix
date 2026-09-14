package com.ravan.orchestrix.scheduler.service;

import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;
import com.ravan.orchestrix.common.exception.ValidationException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class CronCalculator {

    private final CronParser parser = new CronParser(CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX));

    public void validate(String cronExpression) {
        try {
            parser.parse(cronExpression).validate();
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid cron expression '" + cronExpression + "': " + e.getMessage());
        }
    }

    public Optional<Instant> nextFireAfter(String cronExpression, String timezone, Instant after) {
        Cron cron = parser.parse(cronExpression);
        ZoneId zoneId = ZoneId.of(timezone == null || timezone.isBlank() ? "UTC" : timezone);
        ZonedDateTime zonedAfter = after.atZone(zoneId);
        return ExecutionTime.forCron(cron).nextExecution(zonedAfter).map(ZonedDateTime::toInstant);
    }
}
