package com.ravan.orchestrix.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.outbox.entity.OutboxEvent;
import com.ravan.orchestrix.outbox.entity.OutboxStatus;
import com.ravan.orchestrix.outbox.repository.OutboxEventRepository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventPublisherService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public EventPublisherService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(UUID tenantId, UUID aggregateId, OrchestrixEventType eventType, String correlationId,
                         String causationId, Map<String, Object> payload) {
        OutboxEvent event = new OutboxEvent();
        event.setTenantId(tenantId);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType.name());
        event.setSchemaVersion(1);
        event.setCorrelationId(correlationId != null ? correlationId : MDC.get("correlationId"));
        event.setCausationId(causationId);
        event.setPayload(objectMapper.valueToTree(payload == null ? Map.of() : payload));
        event.setOccurredAt(Instant.now());
        event.setStatus(OutboxStatus.PENDING);
        outboxEventRepository.save(event);
    }
}
