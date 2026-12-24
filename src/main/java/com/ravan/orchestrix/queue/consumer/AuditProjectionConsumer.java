package com.ravan.orchestrix.queue.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.event.ProcessedEvent;
import com.ravan.orchestrix.event.ProcessedEventRepository;
import com.ravan.orchestrix.queue.config.RabbitMqConfig;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuditProjectionConsumer {

    private static final String CONSUMER_NAME = "audit-projection";
    private static final Logger log = LoggerFactory.getLogger(AuditProjectionConsumer.class);

    private final ProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    public AuditProjectionConsumer(ProcessedEventRepository processedEventRepository,
                                    ObjectMapper objectMapper) {
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMqConfig.EVENTS_QUEUE)
    @Transactional
    public void onEvent(Message message) throws IOException {
        JsonNode envelope = objectMapper.readTree(message.getBody());
        UUID eventId = UUID.fromString(envelope.get("eventId").asText());
        if (processedEventRepository.existsById(eventId)) {
            return;
        }
        String correlationId = envelope.hasNonNull("correlationId") ? envelope.get("correlationId").asText() : null;
        if (correlationId != null) {
            MDC.put("correlationId", correlationId);
        }
        try {
            log.info("Processed domain event type={} aggregateId={}",
                    envelope.get("eventType").asText(), envelope.get("aggregateId").asText());
            ProcessedEvent processed = new ProcessedEvent();
            processed.setEventId(eventId);
            processed.setConsumerName(CONSUMER_NAME);
            processed.setProcessedAt(Instant.now());
            processedEventRepository.save(processed);
        } finally {
            MDC.remove("correlationId");
        }
    }
}
