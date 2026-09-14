package com.ravan.orchestrix.tenant.dto;

import com.ravan.orchestrix.tenant.entity.MembershipRole;
import jakarta.validation.constraints.NotNull;

public record UpdateMembershipRoleRequest(
        @NotNull MembershipRole role
) {
}
