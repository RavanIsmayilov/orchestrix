package com.ravan.orchestrix.worker.security;

import com.ravan.orchestrix.common.config.OrchestrixProperties;
import com.ravan.orchestrix.common.security.AuthenticatedWorker;
import com.ravan.orchestrix.common.security.TokenHasher;
import com.ravan.orchestrix.worker.entity.WorkerApiKey;
import com.ravan.orchestrix.worker.repository.WorkerApiKeyRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private final WorkerApiKeyRepository workerApiKeyRepository;
    private final TokenHasher tokenHasher;
    private final OrchestrixProperties properties;

    public ApiKeyAuthFilter(WorkerApiKeyRepository workerApiKeyRepository, TokenHasher tokenHasher,
                             OrchestrixProperties properties) {
        this.workerApiKeyRepository = workerApiKeyRepository;
        this.tokenHasher = tokenHasher;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(properties.getSecurity().getApiKeyHeader());
        if (header != null && !header.isBlank() && SecurityContextHolder.getContext().getAuthentication() == null) {
            String hash = tokenHasher.hash(header);
            workerApiKeyRepository.findByKeyHash(hash)
                    .filter(WorkerApiKey::isActive)
                    .ifPresent(key -> {
                        key.setLastUsedAt(Instant.now());
                        workerApiKeyRepository.save(key);
                        AuthenticatedWorker principal = new AuthenticatedWorker(key.getWorkerId(), key.getTenantId(), key.getId());
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
        }
        filterChain.doFilter(request, response);
    }
}
