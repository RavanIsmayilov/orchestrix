package com.ravan.orchestrix.tenant.repository;

import com.ravan.orchestrix.tenant.entity.Membership;
import com.ravan.orchestrix.tenant.entity.MembershipStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    Optional<Membership> findByTenantIdAndUserId(UUID tenantId, UUID userId);

    List<Membership> findByTenantIdAndStatus(UUID tenantId, MembershipStatus status);

    List<Membership> findByUserIdAndStatus(UUID userId, MembershipStatus status);

    Optional<Membership> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, MembershipStatus status);
}
