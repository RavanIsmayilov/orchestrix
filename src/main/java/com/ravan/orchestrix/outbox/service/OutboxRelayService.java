package com.ravan.orchestrix.outbox.service;

import com.ravan.orchestrix.common.config.OrchestrixProperties;
import com.ravan.orchestrix.outbox.entity.OutboxEvent;
import com.ravan.orchestrix.outbox.entity.OutboxStatus;
import com.ravan.orchestrix.outbox.repository.OutboxEventRepository;
import com.ravan.orchestrix.queue.config.RabbitMqConfig;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);
    private static final int MAX_ATTEMPTS = 10;

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final Jackson2JsonMessageConverter messageConverter;
    private final OrchestrixProperties properties;

    public OutboxRelayService(OutboxEventRepository outboxEventRepository, RabbitTemplate rabbitTemplate,
                               Jackson2JsonMessageConverter messageConverter, OrchestrixProperties properties) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.messageConverter = messageConverter;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${orchestrix.outbox.relay-interval-ms:2000}")
    @Transactional
    public void relayPendingEvents() {
        List<OutboxEvent> batch = outboxEventRepository.lockBatchForRelay(properties.getOutbox().getBatchSize());
        for (OutboxEvent event : batch) {
            relayOne(event);
        }
    }

    private void relayOne(OutboxEvent event) {
        try {
            Map<String, Object> envelope = new HashMap<>();
            envelope.put("eventId", event.getId().toString());
            envelope.put("tenantId", event.getTenantId().toString());
            envelope.put("aggregateId", event.getAggregateId().toString());
            envelope.put("eventType", event.getEventType());
            envelope.put("schemaVersion", event.getSchemaVersion());
            envelope.put("correlationId", event.getCorrelationId());
            envelope.put("causationId", event.getCausationId());
            envelope.put("occurredAt", event.getOccurredAt().toString());
            envelope.put("payload", event.getPayload());

            MessageProperties messageProperties = new MessageProperties();
            messageProperties.setContentType("application/json");
            messageProperties.setMessageId(event.getId().toString());
            Message message = messageConverter.toMessage(envelope, messageProperties);

            boolean confirmed = Boolean.TRUE.equals(rabbitTemplate.invoke(operations -> {
                operations.send(RabbitMqConfig.EVENTS_EXCHANGE, RabbitMqConfig.EVENTS_ROUTING_KEY, message);
                return operations.waitForConfirms(10_000);
            }));

            if (confirmed) {
                event.setStatus(OutboxStatus.PUBLISHED);
                event.setPublishedAt(Instant.now());
            } else {
                markFailure(event, "Broker did not confirm publish.");
            }
        } catch (Exception e) {
            log.warn("Failed to relay outbox event {}", event.getId(), e);
            markFailure(event, e.getMessage());
        }
        outboxEventRepository.save(event);
    }

    private void markFailure(OutboxEvent event, String error) {
        event.setAttempts(event.getAttempts() + 1);
        event.setLastError(error);
        if (event.getAttempts() >= MAX_ATTEMPTS) {
            event.setStatus(OutboxStatus.FAILED);
        }
    }
}
