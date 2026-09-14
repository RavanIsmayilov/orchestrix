package com.ravan.orchestrix.auth.service;

import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.auth.dto.AuthResponse;
import com.ravan.orchestrix.auth.entity.RefreshToken;
import com.ravan.orchestrix.auth.repository.RefreshTokenRepository;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.ForbiddenException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.security.TokenHasher;
import com.ravan.orchestrix.identity.entity.User;
import com.ravan.orchestrix.identity.entity.UserStatus;
import com.ravan.orchestrix.identity.repository.UserRepository;
import com.ravan.orchestrix.tenant.entity.Membership;
import com.ravan.orchestrix.tenant.entity.MembershipStatus;
import com.ravan.orchestrix.tenant.repository.MembershipRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final TokenHasher tokenHasher;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, MembershipRepository membershipRepository,
                        RefreshTokenRepository refreshTokenRepository, JwtService jwtService,
                        PasswordEncoder passwordEncoder, TokenHasher tokenHasher, AuditService auditService) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.tokenHasher = tokenHasher;
        this.auditService = auditService;
    }

    @Transactional
    public User register(String email, String rawPassword, String fullName) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already registered: " + email);
        }
        User user = new User();
        user.setEmail(email.toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFullName(fullName);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);
        return user;
    }

    @Transactional
    public AuthResponse login(String email, String rawPassword, UUID requestedTenantId) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (user.getStatus() != UserStatus.ACTIVE || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        List<Membership> memberships = membershipRepository.findByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE);
        if (memberships.isEmpty()) {
            return issueBootstrapTokens(user);
        }
        Membership membership;
        if (requestedTenantId != null) {
            membership = memberships.stream().filter(m -> m.getTenantId().equals(requestedTenantId)).findFirst()
                    .orElseThrow(() -> new ForbiddenException("User is not a member of the requested tenant."));
        } else if (memberships.size() == 1) {
            membership = memberships.get(0);
        } else {
            throw new ForbiddenException("User belongs to multiple tenants; tenantId is required.");
        }
        AuthResponse response = issueTokens(user, membership, null);
        auditService.record(membership.getTenantId(), user.getId(), ActorType.USER, "USER_LOGIN", "User", user.getId(), Map.of());
        return response;
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        String hash = tokenHasher.hash(rawRefreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (!stored.isActive()) {
            refreshTokenRepository.revokeFamily(stored.getFamilyId());
            throw new BadCredentialsException("Refresh token reuse detected; session revoked.");
        }
        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        Membership membership = membershipRepository.findByTenantIdAndUserId(stored.getTenantId(), user.getId())
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("Tenant membership no longer active."));

        stored.setRevokedAt(Instant.now());
        AuthResponse response = issueTokens(user, membership, stored.getFamilyId());
        RefreshToken newest = refreshTokenRepository.findByTokenHash(tokenHasher.hash(response.refreshToken())).orElseThrow();
        stored.setReplacedByTokenId(newest.getId());
        refreshTokenRepository.save(stored);
        return response;
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String hash = tokenHasher.hash(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(t -> {
            refreshTokenRepository.revokeFamily(t.getFamilyId());
        });
    }

    private AuthResponse issueBootstrapTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), null, user.getEmail(), null);
        return new AuthResponse(accessToken, null, jwtService.accessTokenTtlSeconds(), user.getId(), null, null);
    }

    private AuthResponse issueTokens(User user, Membership membership, UUID existingFamilyId) {
        String accessToken = jwtService.generateAccessToken(user.getId(), membership.getTenantId(), user.getEmail(),
                membership.getRole().name());
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();

        RefreshToken token = new RefreshToken();
        token.setUserId(user.getId());
        token.setTenantId(membership.getTenantId());
        token.setTokenHash(tokenHasher.hash(rawRefreshToken));
        token.setFamilyId(existingFamilyId != null ? existingFamilyId : UUID.randomUUID());
        token.setIssuedAt(Instant.now());
        token.setExpiresAt(Instant.now().plusSeconds(jwtService.refreshTokenTtlSeconds()));
        refreshTokenRepository.save(token);

        return new AuthResponse(accessToken, rawRefreshToken, jwtService.accessTokenTtlSeconds(),
                user.getId(), membership.getTenantId(), membership.getRole().name());
    }
}
