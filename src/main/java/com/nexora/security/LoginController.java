package com.nexora.security;

import com.nexora.user.User;
import com.nexora.user.UserRepository;
import com.nexora.tenant.TenantMembership;
import com.nexora.tenant.TenantMembershipRepository;
import com.nexora.tenant.TenantContext;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/auth")
public class LoginController {

    private final UserRepository userRepository;
    private final TenantMembershipRepository membershipRepository;
    private final JwtUtil jwtUtil;
    private final Argon2PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;

    @Value("${jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    public LoginController(UserRepository userRepository,
                           TenantMembershipRepository membershipRepository,
                           JwtUtil jwtUtil,
                           Argon2PasswordEncoder passwordEncoder,
                           LoginAttemptService loginAttemptService,
                           RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestParam String email,
                                   @RequestParam String password,
                                   HttpServletResponse response,
                                   HttpServletRequest request) {
        String identifier = email + ":login";

        // Rate limiting handled in filter, but we can check here too
        // if (loginAttemptService.isLocked(identifier)) { ... }

        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            loginAttemptService.clearRecord(identifier);
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        if (!"active".equals(user.getStatus())) {
            return ResponseEntity.status(403).body(Map.of("error", "Account is not active"));
        }

        loginAttemptService.clearRecord(identifier);

        // Get user's active tenant memberships
        List<TenantMembership> memberships = membershipRepository.findByUserIdAndStatus(user.getId(), "active");

        // Set tenant context based on membership count
        if (memberships.size() == 1) {
            // Auto-select: exactly one active membership
            TenantMembership membership = memberships.get(0);
            TenantContext.setCurrentTenantId(membership.getTenant().getId());
            TenantContext.setCurrentUserRole(membership.getRole().getName());
            TenantContext.setCurrentUserPermissions(
                membership.getRole().getPermissions().stream()
                    .map(rp -> rp.getPermission().getCode())
                    .collect(Collectors.toList())
            );
        } else if (memberships.size() > 1) {
            // Multiple memberships: store IDs but require explicit selection
            TenantContext.setCurrentUserTenantIds(
                memberships.stream()
                    .map(m -> m.getTenant().getId().toString())
                    .collect(Collectors.toList())
            );
        } else {
            // No active memberships
            return ResponseEntity.status(403).body(Map.of("error", "User has no active tenant memberships"));
        }

        String accessToken = jwtUtil.generateAccessToken(user.getId());
        String refreshToken = refreshTokenService.rotateRefreshToken(null);

        // Set HttpOnly cookies
        Cookie accessCookie = new Cookie("ACCESS_TOKEN", accessToken);
        accessCookie.setHttpOnly(true);
        accessCookie.setSecure(true);
        accessCookie.setPath("/");
        accessCookie.setMaxAge((int) (jwtUtil.extractExpiration(accessToken).getTime() - System.currentTimeMillis()) / 1000);
        response.addCookie(accessCookie);

        Cookie refreshCookie = new Cookie("REFRESH_TOKEN", refreshToken);
        refreshCookie.setHttpOnly(true);
        refreshCookie.setSecure(true);
        refreshCookie.setPath("/api/v1/auth/refresh");
        refreshCookie.setMaxAge((int) (refreshTokenExpirationMs / 1000));
        response.addCookie(refreshCookie);

        // Set up security context with user_id only
        Authentication auth = new UsernamePasswordAuthenticationToken(user.getId(), null);
        SecurityContextHolder.getContext().setAuthentication(auth);

        return ResponseEntity.ok(Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "message", "Login successful"
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        // Revoke the refresh token on logout
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("REFRESH_TOKEN".equals(cookie.getName())) {
                    refreshTokenService.revokeRefreshToken(cookie.getValue());
                    break;
                }
            }
        }

        Cookie accessCookie = new Cookie("ACCESS_TOKEN", null);
        accessCookie.setHttpOnly(true);
        accessCookie.setSecure(true);
        accessCookie.setPath("/");
        accessCookie.setMaxAge(0);
        response.addCookie(accessCookie);

        Cookie refreshCookie = new Cookie("REFRESH_TOKEN", null);
        refreshCookie.setHttpOnly(true);
        refreshCookie.setSecure(true);
        refreshCookie.setPath("/api/v1/auth/refresh");
        refreshCookie.setMaxAge(0);
        response.addCookie(refreshCookie);

        SecurityContextHolder.clearContext();
        TenantContext.clear();

        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(jakarta.servlet.http.HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = null;
        var cookies = request.getCookies();
        if (cookies != null) {
            for (var cookie : cookies) {
                if ("REFRESH_TOKEN".equals(cookie.getName())) {
                    refreshToken = cookie.getValue();
                    break;
                }
            }
        }

        if (refreshToken == null || !refreshTokenService.validateRefreshToken(refreshToken)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid refresh token"));
        }

        Long userId = jwtUtil.extractUserId(refreshToken);
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not found"));
        }

        // Refresh token rotation: revoke old token, issue new one
        refreshTokenService.revokeRefreshToken(refreshToken);

        String newAccessToken = jwtUtil.generateAccessToken(user.getId());

        // Set HttpOnly cookies
        Cookie accessCookie = new Cookie("ACCESS_TOKEN", newAccessToken);
        accessCookie.setHttpOnly(true);
        accessCookie.setSecure(true);
        accessCookie.setPath("/");
        accessCookie.setMaxAge((int) (jwtUtil.extractExpiration(newAccessToken).getTime() - System.currentTimeMillis()) / 1000);
        response.addCookie(accessCookie);

        // Issue new refresh token
        String newRefreshToken = refreshTokenService.rotateRefreshToken(refreshToken);
        Cookie refreshCookie = new Cookie("REFRESH_TOKEN", newRefreshToken);
        refreshCookie.setHttpOnly(true);
        refreshCookie.setSecure(true);
        refreshCookie.setPath("/api/v1/auth/refresh");
        refreshCookie.setMaxAge((int) (refreshTokenExpirationMs / 1000));
        response.addCookie(refreshCookie);

        return ResponseEntity.ok(Map.of("message", "Token refreshed"));
    }
}
