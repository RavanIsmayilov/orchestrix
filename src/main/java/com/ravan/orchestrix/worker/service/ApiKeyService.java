package com.ravan.orchestrix.worker.service;

import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.security.TokenHasher;
import com.ravan.orchestrix.worker.entity.WorkerApiKey;
import com.ravan.orchestrix.worker.repository.WorkerApiKeyRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApiKeyService {

    private final WorkerApiKeyRepository workerApiKeyRepository;
    private final TokenHasher tokenHasher;
    private final AuditService auditService;

    public ApiKeyService(WorkerApiKeyRepository workerApiKeyRepository, TokenHasher tokenHasher, AuditService auditService) {
        this.workerApiKeyRepository = workerApiKeyRepository;
        this.tokenHasher = tokenHasher;
        this.auditService = auditService;
    }

    public record IssuedKey(WorkerApiKey entity, String rawKey) {
    }

    @Transactional
    public IssuedKey issue(UUID tenantId, UUID actingUserId, UUID workerId, String name, Instant expiresAt) {
        String rawKey = "ork_" + tokenHasher.generateSecureToken();
        WorkerApiKey key = new WorkerApiKey();
        key.setTenantId(tenantId);
        key.setWorkerId(workerId);
        key.setName(name);
        key.setKeyPrefix(rawKey.substring(0, Math.min(12, rawKey.length())));
        key.setKeyHash(tokenHasher.hash(rawKey));
        key.setExpiresAt(expiresAt);
        key = workerApiKeyRepository.save(key);
        auditService.record(tenantId, actingUserId, ActorType.USER, "API_KEY_ISSUED", "WorkerApiKey", key.getId(),
                Map.of("workerId", workerId.toString(), "name", name));
        return new IssuedKey(key, rawKey);
    }

    @Transactional(readOnly = true)
    public List<WorkerApiKey> list(UUID tenantId, UUID workerId) {
        return workerApiKeyRepository.findByWorkerIdAndTenantId(workerId, tenantId);
    }

    @Transactional
    public void revoke(UUID tenantId, UUID actingUserId, UUID keyId) {
        WorkerApiKey key = workerApiKeyRepository.findByIdAndTenantId(keyId, tenantId)
                .orElseThrow(() -> new NotFoundException("API key not found: " + keyId));
        key.setRevokedAt(Instant.now());
        workerApiKeyRepository.save(key);
        auditService.record(tenantId, actingUserId, ActorType.USER, "API_KEY_REVOKED", "WorkerApiKey", key.getId(), Map.of());
    }

    @Transactional
    public IssuedKey rotate(UUID tenantId, UUID actingUserId, UUID keyId) {
        WorkerApiKey old = workerApiKeyRepository.findByIdAndTenantId(keyId, tenantId)
                .orElseThrow(() -> new NotFoundException("API key not found: " + keyId));
        old.setRevokedAt(Instant.now());
        workerApiKeyRepository.save(old);
        IssuedKey issued = issue(tenantId, actingUserId, old.getWorkerId(), old.getName() + " (rotated)", old.getExpiresAt());
        auditService.record(tenantId, actingUserId, ActorType.USER, "API_KEY_ROTATED", "WorkerApiKey", issued.entity().getId(),
                Map.of("previousKeyId", keyId.toString()));
        return issued;
    }
}
