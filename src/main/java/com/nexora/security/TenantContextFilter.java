package com.nexora.security;

import com.nexora.tenant.TenantContext;
import com.nexora.tenant.TenantMembership;
import com.nexora.tenant.TenantMembershipRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class TenantContextFilter extends OncePerRequestFilter {

    @Value("${tenant.header-name:X-Tenant-ID}")
    private String tenantHeaderName;

    private final JwtUtil jwtUtil;
    private final TenantMembershipRepository membershipRepository;

    public TenantContextFilter(JwtUtil jwtUtil, TenantMembershipRepository membershipRepository) {
        this.jwtUtil = jwtUtil;
        this.membershipRepository = membershipRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) {
                Long userId = (Long) auth.getPrincipal();

                // Count user's active memberships
                long activeMembershipCount = membershipRepository.countByUserIdAndStatus(userId, "active");

                String tenantHeader = request.getHeader(tenantHeaderName);

                if (activeMembershipCount == 1) {
                    // AUTOMATIC TENANT SELECTION: User has exactly one active membership
                    // Auto-select that tenant - do NOT require X-Tenant-ID header
                    TenantMembership membership = membershipRepository.findFirstByUserIdAndStatus(userId, "active")
                            .orElseThrow();

                    Long autoTenantId = membership.getTenant().getId();
                    TenantContext.setCurrentTenantId(autoTenantId);
                    TenantContext.setCurrentTenantSubdomain(membership.getTenant().getSubdomain());
                    TenantContext.setCurrentUserRole(membership.getRole().getName());

                    List<String> permissions = membership.getRole().getPermissions().stream()
                            .map(rp -> rp.getPermission().getCode())
                            .collect(Collectors.toList());
                    TenantContext.setCurrentUserPermissions(permissions);
                    TenantContext.setCurrentUserTenantIds(List.of(String.valueOf(autoTenantId)));

                } else if (activeMembershipCount > 1) {
                    // EXPLICIT TENANT SELECTION: User has multiple active memberships
                    if (tenantHeader != null && !tenantHeader.trim().isEmpty()) {
                        Long requestedTenantId = Long.valueOf(tenantHeader.trim());

                        // Verify against active database membership
                        TenantMembership membership = membershipRepository.findByUserIdAndTenantIdAndStatus(
                                userId, requestedTenantId, "active").orElse(null);

                        if (membership != null) {
                            // Valid membership - set tenant context
                            TenantContext.setCurrentTenantId(requestedTenantId);
                            TenantContext.setCurrentTenantSubdomain(membership.getTenant().getSubdomain());
                            TenantContext.setCurrentUserRole(membership.getRole().getName());

                            List<String> permissions = membership.getRole().getPermissions().stream()
                                    .map(rp -> rp.getPermission().getCode())
                                    .collect(Collectors.toList());
                            TenantContext.setCurrentUserPermissions(permissions);
                            TenantContext.setCurrentUserTenantIds(List.of(tenantHeader.trim()));
                        } else {
                            // Invalid tenant - not an active membership for this user
                            TenantContext.clear();
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            return;
                        }
                    } else {
                        // No X-Tenant-ID provided - require explicit selection
                        TenantContext.clear();
                        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        return;
                    }
                } else {
                    // NO ACTIVE MEMBERSHIPS: Clear tenant context and reject tenant-scoped operations
                    TenantContext.clear();
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            // CRITICAL: Clear tenant context after every request to prevent leakage
            TenantContext.clear();
        }
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
