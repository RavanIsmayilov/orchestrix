package com.ravan.orchestrix.audit.controller;

import com.ravan.orchestrix.audit.dto.AuditRecordResponse;
import com.ravan.orchestrix.audit.entity.AuditRecord;
import com.ravan.orchestrix.audit.repository.AuditRecordRepository;
import com.ravan.orchestrix.common.security.CurrentPrincipal;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@org.springframework.web.bind.annotation.RequestMapping("/api/v1/audit")
public class AuditController {

    private final AuditRecordRepository auditRecordRepository;

    public AuditController(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public Page<AuditRecordResponse> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        UUID tenantId = CurrentPrincipal.tenantId();
        Page<AuditRecord> result;
        PageRequest pageable = PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        if (entityType != null && entityId != null) {
            result = auditRecordRepository.findByTenantIdAndEntityTypeAndEntityIdOrderByCreatedAtDesc(
                    tenantId, entityType, entityId, pageable);
        } else {
            result = auditRecordRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        }
        return result.map(this::toResponse);
    }

    private AuditRecordResponse toResponse(AuditRecord r) {
        return new AuditRecordResponse(r.getId(), r.getTenantId(), r.getActorUserId(), r.getActorType(),
                r.getAction(), r.getEntityType(), r.getEntityId(), r.getMetadata(), r.getCorrelationId(), r.getCreatedAt());
    }
}
