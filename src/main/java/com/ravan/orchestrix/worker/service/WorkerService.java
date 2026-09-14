package com.ravan.orchestrix.worker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.worker.entity.Worker;
import com.ravan.orchestrix.worker.entity.WorkerStatus;
import com.ravan.orchestrix.worker.repository.WorkerRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkerService {

    private final WorkerRepository workerRepository;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public WorkerService(WorkerRepository workerRepository, ObjectMapper objectMapper, AuditService auditService) {
        this.workerRepository = workerRepository;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Transactional
    public Worker register(UUID tenantId, String name, List<String> queues, Map<String, Object> capabilities, int maxConcurrency) {
        Worker worker = new Worker();
        worker.setTenantId(tenantId);
        worker.setName(name);
        worker.setQueues(objectMapper.valueToTree(queues));
        worker.setCapabilities(capabilities == null ? objectMapper.createObjectNode() : objectMapper.valueToTree(capabilities));
        worker.setMaxConcurrency(maxConcurrency);
        worker.setStatus(WorkerStatus.ONLINE);
        worker.setLastHeartbeatAt(Instant.now());
        return workerRepository.save(worker);
    }

    @Transactional(readOnly = true)
    public Worker getById(UUID tenantId, UUID id) {
        return workerRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new NotFoundException("Worker not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Worker> list(UUID tenantId) {
        return workerRepository.findByTenantId(tenantId);
    }

    @Transactional
    public Worker heartbeat(UUID tenantId, UUID workerId, Integer activeTaskCount) {
        Worker worker = getById(tenantId, workerId);
        worker.setLastHeartbeatAt(Instant.now());
        if (worker.getStatus() == WorkerStatus.OFFLINE) {
            worker.setStatus(WorkerStatus.ONLINE);
        }
        if (activeTaskCount != null) {
            worker.setActiveTaskCount(activeTaskCount);
        }
        return workerRepository.save(worker);
    }

    @Transactional
    public Worker drain(UUID tenantId, UUID actingUserId, UUID workerId) {
        Worker worker = getById(tenantId, workerId);
        worker.setStatus(WorkerStatus.DRAINING);
        worker = workerRepository.save(worker);
        auditService.record(tenantId, actingUserId, ActorType.USER, "WORKER_DRAINING", "Worker", worker.getId(), Map.of());
        return worker;
    }

    @Transactional
    public Worker markOffline(UUID tenantId, UUID actingUserId, UUID workerId) {
        Worker worker = getById(tenantId, workerId);
        worker.setStatus(WorkerStatus.OFFLINE);
        worker = workerRepository.save(worker);
        auditService.record(tenantId, actingUserId, ActorType.USER, "WORKER_OFFLINE", "Worker", worker.getId(), Map.of());
        return worker;
    }
}
