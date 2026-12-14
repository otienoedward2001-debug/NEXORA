package com.nexora.tenant;

import com.nexora.user.User;
import com.nexora.user.UserRepository;
import com.nexora.tenant.TenantContext;
import com.nexora.security.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantSwitchController {

    private final UserRepository userRepository;
    private final TenantMembershipRepository membershipRepository;
    private final JwtUtil jwtUtil;

    @Value("${jwt.access-token-expiration-ms:900000}")
    private long accessTokenExpirationMs;

    public TenantSwitchController(UserRepository userRepository,
                                  TenantMembershipRepository membershipRepository,
                                  JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/switch")
    public ResponseEntity<?> switchTenant(@RequestParam Long tenantId,
                                          HttpServletResponse response) {
        Long userId = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        // Verify membership - never trust client-supplied tenant ID
        TenantMembership membership = membershipRepository.findByUserIdAndTenantIdAndStatus(
                userId, tenantId, "active")
                .orElse(null);

        if (membership == null) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "User is not an active member of tenant: " + tenantId));
        }

        // Set tenant context
        TenantContext.setCurrentTenantId(tenantId);
        TenantContext.setCurrentTenantSubdomain(membership.getTenant().getSubdomain());
        TenantContext.setCurrentUserRole(membership.getRole().getName());

        List<String> permissions = membership.getRole().getPermissions().stream()
                .map(rp -> rp.getPermission().getCode())
                .collect(Collectors.toList());
        TenantContext.setCurrentUserPermissions(permissions);

        return ResponseEntity.ok(Map.of(
                "tenantId", tenantId,
                "tenantName", membership.getTenant().getBusinessName(),
                "role", membership.getRole().getName(),
                "message", "Tenant switched successfully"
        ));
    }

    @GetMapping("/current")
    public ResponseEntity<?> getCurrentTenant() {
        Long tenantId = TenantContext.getCurrentTenantId();
        if (tenantId == null) {
            return ResponseEntity.status(400).body(Map.of("error", "No active tenant context"));
        }

        return ResponseEntity.ok(Map.of(
                "tenantId", tenantId,
                "subdomain", TenantContext.getCurrentTenantSubdomain(),
                "role", TenantContext.getCurrentUserRole(),
                "permissions", TenantContext.getCurrentUserPermissions()
        ));
    }
}