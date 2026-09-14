package com.ravan.orchestrix.metrics;

import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.repository.TaskExecutionRepository;
import com.ravan.orchestrix.outbox.entity.OutboxStatus;
import com.ravan.orchestrix.outbox.repository.OutboxEventRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;

@Configuration
public class GaugeMetricsConfig {

    private final MeterRegistry meterRegistry;
    private final TaskExecutionRepository taskExecutionRepository;
    private final OutboxEventRepository outboxEventRepository;

    public GaugeMetricsConfig(MeterRegistry meterRegistry, TaskExecutionRepository taskExecutionRepository,
                               OutboxEventRepository outboxEventRepository) {
        this.meterRegistry = meterRegistry;
        this.taskExecutionRepository = taskExecutionRepository;
        this.outboxEventRepository = outboxEventRepository;
    }

    @PostConstruct
    public void registerGauges() {
        meterRegistry.gauge("orchestrix.queue.ready_depth", taskExecutionRepository,
                repo -> (double) repo.countByStatus(TaskExecutionStatus.READY));
        meterRegistry.gauge("orchestrix.outbox.backlog", outboxEventRepository,
                repo -> repo.countByStatus(OutboxStatus.PENDING));
    }
}
