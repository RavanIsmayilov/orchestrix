package com.ravan.orchestrix.worker.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.worker.dto.ApiKeyResponse;
import com.ravan.orchestrix.worker.dto.CreateApiKeyRequest;
import com.ravan.orchestrix.worker.dto.RegisterWorkerRequest;
import com.ravan.orchestrix.worker.dto.WorkerResponse;
import com.ravan.orchestrix.worker.entity.WorkerApiKey;
import com.ravan.orchestrix.worker.mapper.WorkerMapper;
import com.ravan.orchestrix.worker.service.ApiKeyService;
import com.ravan.orchestrix.worker.service.WorkerService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workers")
public class WorkerController {

    private final WorkerService workerService;
    private final WorkerMapper workerMapper;
    private final ApiKeyService apiKeyService;

    public WorkerController(WorkerService workerService, WorkerMapper workerMapper, ApiKeyService apiKeyService) {
        this.workerService = workerService;
        this.workerMapper = workerMapper;
        this.apiKeyService = apiKeyService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkerResponse register(@Valid @RequestBody RegisterWorkerRequest request) {
        var worker = workerService.register(CurrentPrincipal.tenantId(), request.name(), request.queues(),
                request.capabilities(), request.maxConcurrency());
        return workerMapper.toResponse(worker);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR','VIEWER')")
    public List<WorkerResponse> list() {
        return workerService.list(CurrentPrincipal.tenantId()).stream().map(workerMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR','VIEWER')")
    public WorkerResponse get(@PathVariable UUID id) {
        return workerMapper.toResponse(workerService.getById(CurrentPrincipal.tenantId(), id));
    }

    @PostMapping("/{id}/drain")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public WorkerResponse drain(@PathVariable UUID id) {
        return workerMapper.toResponse(workerService.drain(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), id));
    }

    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public WorkerResponse markOffline(@PathVariable UUID id) {
        return workerMapper.toResponse(workerService.markOffline(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), id));
    }

    @PostMapping("/{id}/api-keys")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiKeyResponse issueApiKey(@PathVariable UUID id, @Valid @RequestBody CreateApiKeyRequest request) {
        var issued = apiKeyService.issue(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), id, request.name(), request.expiresAt());
        return toApiKeyResponse(issued.entity(), issued.rawKey());
    }

    @GetMapping("/{id}/api-keys")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public List<ApiKeyResponse> listApiKeys(@PathVariable UUID id) {
        return apiKeyService.list(CurrentPrincipal.tenantId(), id).stream()
                .map(k -> toApiKeyResponse(k, null)).toList();
    }

    @PostMapping("/api-keys/{keyId}/revoke")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeApiKey(@PathVariable UUID keyId) {
        apiKeyService.revoke(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), keyId);
    }

    @PostMapping("/api-keys/{keyId}/rotate")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ApiKeyResponse rotateApiKey(@PathVariable UUID keyId) {
        var issued = apiKeyService.rotate(CurrentPrincipal.tenantId(), CurrentPrincipal.userId(), keyId);
        return toApiKeyResponse(issued.entity(), issued.rawKey());
    }

    private ApiKeyResponse toApiKeyResponse(WorkerApiKey key, String rawKey) {
        return new ApiKeyResponse(key.getId(), key.getName(), key.getKeyPrefix(), rawKey, key.getExpiresAt(), key.getCreatedAt());
    }
}
