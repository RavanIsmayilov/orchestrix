package com.ravan.orchestrix.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class OrchestrixMetrics {

    private final MeterRegistry registry;
    private final Counter executionsSucceeded;
    private final Counter executionsFailed;
    private final Counter executionsRunning;
    private final Counter tasksRetried;
    private final Counter tasksDeadLettered;
    private final Counter leaseExpirations;
    private final Counter schedulerTicks;
    private final Counter schedulerMisfires;

    public OrchestrixMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.executionsSucceeded = Counter.builder("orchestrix.executions.succeeded").register(registry);
        this.executionsFailed = Counter.builder("orchestrix.executions.failed").register(registry);
        this.executionsRunning = Counter.builder("orchestrix.executions.started").register(registry);
        this.tasksRetried = Counter.builder("orchestrix.tasks.retried").register(registry);
        this.tasksDeadLettered = Counter.builder("orchestrix.tasks.dead_lettered").register(registry);
        this.leaseExpirations = Counter.builder("orchestrix.tasks.lease_expirations").register(registry);
        this.schedulerTicks = Counter.builder("orchestrix.scheduler.ticks").register(registry);
        this.schedulerMisfires = Counter.builder("orchestrix.scheduler.misfires").register(registry);
    }

    public void executionStarted() {
        executionsRunning.increment();
    }

    public void executionSucceeded() {
        executionsSucceeded.increment();
    }

    public void executionFailed() {
        executionsFailed.increment();
    }

    public void taskRetried() {
        tasksRetried.increment();
    }

    public void taskDeadLettered() {
        tasksDeadLettered.increment();
    }

    public void leaseExpired() {
        leaseExpirations.increment();
    }

    public void schedulerTick() {
        schedulerTicks.increment();
    }

    public void schedulerMisfire() {
        schedulerMisfires.increment();
    }

    public void recordExecutionDuration(long millis) {
        Timer.builder("orchestrix.executions.duration")
                .register(registry)
                .record(millis, TimeUnit.MILLISECONDS);
    }
}
