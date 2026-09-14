package com.ravan.orchestrix.audit.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.entity.AuditRecord;
import com.ravan.orchestrix.audit.repository.AuditRecordRepository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditRecordRepository auditRecordRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditRecordRepository auditRecordRepository, ObjectMapper objectMapper) {
        this.auditRecordRepository = auditRecordRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID tenantId, UUID actorUserId, ActorType actorType, String action,
                        String entityType, UUID entityId, Map<String, Object> metadata) {
        AuditRecord record = new AuditRecord();
        record.setTenantId(tenantId);
        record.setActorUserId(actorUserId);
        record.setActorType(actorType.name());
        record.setAction(action);
        record.setEntityType(entityType);
        record.setEntityId(entityId);
        record.setCorrelationId(MDC.get("correlationId"));
        record.setCreatedAt(Instant.now());
        JsonNode node = metadata == null ? objectMapper.createObjectNode() : objectMapper.valueToTree(metadata);
        record.setMetadata(node);
        auditRecordRepository.save(record);
    }
}
