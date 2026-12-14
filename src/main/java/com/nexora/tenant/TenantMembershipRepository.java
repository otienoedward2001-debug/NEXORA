package com.nexora.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TenantMembershipRepository extends JpaRepository<TenantMembership, Long> {
    List<TenantMembership> findByUserIdAndStatus(Long userId, String status);
    Optional<TenantMembership> findFirstByUserIdAndStatus(Long userId, String status);
    long countByUserIdAndStatus(Long userId, String status);
    Optional<TenantMembership> findByUserIdAndTenantIdAndStatus(Long userId, Long tenantId, String status);
}