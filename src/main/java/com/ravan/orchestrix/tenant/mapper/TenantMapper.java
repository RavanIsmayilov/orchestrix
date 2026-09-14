package com.ravan.orchestrix.tenant.mapper;

import com.ravan.orchestrix.tenant.dto.MembershipResponse;
import com.ravan.orchestrix.tenant.dto.TenantResponse;
import com.ravan.orchestrix.tenant.entity.Membership;
import com.ravan.orchestrix.tenant.entity.Tenant;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TenantMapper {

    TenantResponse toResponse(Tenant tenant);

    default MembershipResponse toMembershipResponse(Membership membership, String userEmail) {
        return new MembershipResponse(
                membership.getId(),
                membership.getTenantId(),
                membership.getUserId(),
                userEmail,
                membership.getRole().name(),
                membership.getStatus().name(),
                membership.getCreatedAt()
        );
    }
}
