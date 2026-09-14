package com.ravan.orchestrix.common.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class AuthenticatedWorker implements UserDetails {

    private final UUID workerId;
    private final UUID tenantId;
    private final UUID apiKeyId;

    public AuthenticatedWorker(UUID workerId, UUID tenantId, UUID apiKeyId) {
        this.workerId = workerId;
        this.tenantId = tenantId;
        this.apiKeyId = apiKeyId;
    }

    public UUID getWorkerId() {
        return workerId;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getApiKeyId() {
        return apiKeyId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_WORKER"));
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return workerId.toString();
    }
}
