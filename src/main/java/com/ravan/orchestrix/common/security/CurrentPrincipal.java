package com.ravan.orchestrix.common.security;

import com.ravan.orchestrix.common.exception.ForbiddenException;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentPrincipal {

    private CurrentPrincipal() {
    }

    public static UUID tenantId() {
        Object principal = authentication().getPrincipal();
        if (principal instanceof AuthenticatedUser u) {
            return u.getTenantId();
        }
        if (principal instanceof AuthenticatedWorker w) {
            return w.getTenantId();
        }
        throw new ForbiddenException("No authenticated tenant context.");
    }

    public static UUID userId() {
        Object principal = authentication().getPrincipal();
        if (principal instanceof AuthenticatedUser u) {
            return u.getUserId();
        }
        throw new ForbiddenException("No authenticated user context.");
    }

    public static AuthenticatedWorker worker() {
        Object principal = authentication().getPrincipal();
        if (principal instanceof AuthenticatedWorker w) {
            return w;
        }
        throw new ForbiddenException("No authenticated worker context.");
    }

    public static String role() {
        Object principal = authentication().getPrincipal();
        if (principal instanceof AuthenticatedUser u) {
            return u.getRole();
        }
        return null;
    }

    private static Authentication authentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ForbiddenException("No authenticated principal.");
        }
        return auth;
    }
}
