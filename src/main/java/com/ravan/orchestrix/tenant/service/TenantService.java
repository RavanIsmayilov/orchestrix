package com.ravan.orchestrix.tenant.service;

import com.ravan.orchestrix.audit.entity.ActorType;
import com.ravan.orchestrix.audit.service.AuditService;
import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.ForbiddenException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.identity.entity.User;
import com.ravan.orchestrix.identity.repository.UserRepository;
import com.ravan.orchestrix.tenant.entity.Membership;
import com.ravan.orchestrix.tenant.entity.MembershipRole;
import com.ravan.orchestrix.tenant.entity.MembershipStatus;
import com.ravan.orchestrix.tenant.entity.Tenant;
import com.ravan.orchestrix.tenant.entity.TenantStatus;
import com.ravan.orchestrix.tenant.repository.MembershipRepository;
import com.ravan.orchestrix.tenant.repository.TenantRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public TenantService(TenantRepository tenantRepository, MembershipRepository membershipRepository,
                          UserRepository userRepository, AuditService auditService) {
        this.tenantRepository = tenantRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Tenant createTenant(String name, String slug, String timezone, UUID ownerUserId) {
        if (tenantRepository.existsBySlug(slug)) {
            throw new ConflictException("Tenant slug already in use: " + slug);
        }
        Tenant tenant = new Tenant();
        tenant.setName(name);
        tenant.setSlug(slug);
        tenant.setTimezone(timezone == null || timezone.isBlank() ? "UTC" : timezone);
        tenant.setStatus(TenantStatus.ACTIVE);
        tenant = tenantRepository.save(tenant);

        Membership owner = new Membership();
        owner.setTenantId(tenant.getId());
        owner.setUserId(ownerUserId);
        owner.setRole(MembershipRole.OWNER);
        owner.setStatus(MembershipStatus.ACTIVE);
        membershipRepository.save(owner);

        auditService.record(tenant.getId(), ownerUserId, ActorType.USER, "TENANT_CREATED", "Tenant", tenant.getId(),
                Map.of("name", name, "slug", slug));
        return tenant;
    }

    @Transactional(readOnly = true)
    public Tenant getById(UUID id) {
        return tenantRepository.findById(id).orElseThrow(() -> new NotFoundException("Tenant not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Membership> listMembers(UUID tenantId) {
        return membershipRepository.findByTenantIdAndStatus(tenantId, MembershipStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public Membership requireMembership(UUID tenantId, UUID userId) {
        return membershipRepository.findByTenantIdAndUserId(tenantId, userId)
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("User is not a member of this tenant."));
    }

    @Transactional
    public Membership inviteMember(UUID tenantId, UUID actingUserId, String email, MembershipRole role) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new NotFoundException("User not found: " + email));
        Membership existing = membershipRepository.findByTenantIdAndUserId(tenantId, user.getId()).orElse(null);
        if (existing != null && existing.getStatus() == MembershipStatus.ACTIVE) {
            throw new ConflictException("User is already a member of this tenant.");
        }
        Membership membership = existing != null ? existing : new Membership();
        membership.setTenantId(tenantId);
        membership.setUserId(user.getId());
        membership.setRole(role);
        membership.setStatus(MembershipStatus.ACTIVE);
        membership = membershipRepository.save(membership);
        auditService.record(tenantId, actingUserId, ActorType.USER, "MEMBER_INVITED", "Membership", membership.getId(),
                Map.of("email", email, "role", role.name()));
        return membership;
    }

    @Transactional
    public Membership updateMemberRole(UUID tenantId, UUID actingUserId, UUID membershipId, MembershipRole role) {
        Membership membership = membershipRepository.findByIdAndTenantId(membershipId, tenantId)
                .orElseThrow(() -> new NotFoundException("Membership not found: " + membershipId));
        if (membership.getRole() == MembershipRole.OWNER && role != MembershipRole.OWNER) {
            long owners = membershipRepository.findByTenantIdAndStatus(tenantId, MembershipStatus.ACTIVE).stream()
                    .filter(m -> m.getRole() == MembershipRole.OWNER).count();
            if (owners <= 1) {
                throw new ConflictException("Cannot demote the last remaining OWNER of a tenant.");
            }
        }
        MembershipRole previous = membership.getRole();
        membership.setRole(role);
        membership = membershipRepository.save(membership);
        auditService.record(tenantId, actingUserId, ActorType.USER, "MEMBER_ROLE_UPDATED", "Membership", membership.getId(),
                Map.of("previousRole", previous.name(), "newRole", role.name()));
        return membership;
    }

    @Transactional
    public void removeMember(UUID tenantId, UUID actingUserId, UUID membershipId) {
        Membership membership = membershipRepository.findByIdAndTenantId(membershipId, tenantId)
                .orElseThrow(() -> new NotFoundException("Membership not found: " + membershipId));
        if (membership.getRole() == MembershipRole.OWNER) {
            long owners = membershipRepository.findByTenantIdAndStatus(tenantId, MembershipStatus.ACTIVE).stream()
                    .filter(m -> m.getRole() == MembershipRole.OWNER).count();
            if (owners <= 1) {
                throw new ConflictException("Cannot remove the last remaining OWNER of a tenant.");
            }
        }
        membership.setStatus(MembershipStatus.REMOVED);
        membershipRepository.save(membership);
        auditService.record(tenantId, actingUserId, ActorType.USER, "MEMBER_REMOVED", "Membership", membership.getId(),
                Map.of("userId", membership.getUserId().toString()));
    }
}
