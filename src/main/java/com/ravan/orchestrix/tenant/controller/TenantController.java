package com.ravan.orchestrix.tenant.controller;

import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.identity.repository.UserRepository;
import com.ravan.orchestrix.tenant.dto.CreateTenantRequest;
import com.ravan.orchestrix.tenant.dto.InviteMemberRequest;
import com.ravan.orchestrix.tenant.dto.MembershipResponse;
import com.ravan.orchestrix.tenant.dto.TenantResponse;
import com.ravan.orchestrix.tenant.dto.UpdateMembershipRoleRequest;
import com.ravan.orchestrix.tenant.entity.Membership;
import com.ravan.orchestrix.tenant.entity.Tenant;
import com.ravan.orchestrix.tenant.mapper.TenantMapper;
import com.ravan.orchestrix.tenant.service.TenantService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantController {

    private final TenantService tenantService;
    private final TenantMapper tenantMapper;
    private final UserRepository userRepository;

    public TenantController(TenantService tenantService, TenantMapper tenantMapper, UserRepository userRepository) {
        this.tenantService = tenantService;
        this.tenantMapper = tenantMapper;
        this.userRepository = userRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantResponse create(@Valid @RequestBody CreateTenantRequest request) {
        Tenant tenant = tenantService.createTenant(request.name(), request.slug(), request.timezone(),
                CurrentPrincipal.userId());
        return tenantMapper.toResponse(tenant);
    }

    @GetMapping("/{tenantId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','DEVELOPER','OPERATOR','VIEWER')")
    public TenantResponse get(@PathVariable UUID tenantId) {
        return tenantMapper.toResponse(tenantService.getById(tenantId));
    }

    @GetMapping("/{tenantId}/members")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','OPERATOR')")
    public List<MembershipResponse> listMembers(@PathVariable UUID tenantId) {
        return tenantService.listMembers(tenantId).stream()
                .map(m -> tenantMapper.toMembershipResponse(m, emailOf(m.getUserId())))
                .toList();
    }

    @PostMapping("/{tenantId}/members")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public MembershipResponse invite(@PathVariable UUID tenantId, @Valid @RequestBody InviteMemberRequest request) {
        Membership membership = tenantService.inviteMember(tenantId, CurrentPrincipal.userId(),
                request.email(), request.role());
        return tenantMapper.toMembershipResponse(membership, request.email());
    }

    @PutMapping("/{tenantId}/members/{membershipId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public MembershipResponse updateRole(@PathVariable UUID tenantId, @PathVariable UUID membershipId,
                                          @Valid @RequestBody UpdateMembershipRoleRequest request) {
        Membership membership = tenantService.updateMemberRole(tenantId, CurrentPrincipal.userId(), membershipId,
                request.role());
        return tenantMapper.toMembershipResponse(membership, emailOf(membership.getUserId()));
    }

    @DeleteMapping("/{tenantId}/members/{membershipId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID tenantId, @PathVariable UUID membershipId) {
        tenantService.removeMember(tenantId, CurrentPrincipal.userId(), membershipId);
    }

    private String emailOf(UUID userId) {
        return userRepository.findById(userId).map(u -> u.getEmail()).orElse(null);
    }
}
