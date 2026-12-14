package com.nexora.security;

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
import java.time.Instant;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    @Value("${security.rate-limiting.max-attempts:5}")
    private int maxAttempts;

    @Value("${security.rate-limiting.lockout-duration-minutes:15}")
    private int lockoutDurationMinutes;

    private final LoginAttemptService loginAttemptService;

    public RateLimitingFilter(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        // Only rate limit auth endpoints
        if (!path.contains("/auth/login")) {
            filterChain.doFilter(request, response);
            return;
        }

        String identifier = getIdentifier(request);
        Instant now = Instant.now();

        // Use service to find-or-create attempt within a transaction (pessimistic locking applies)
        LoginAttemptEntity attempt = loginAttemptService.findAndLock(identifier);
        loginAttemptService.incrementAndCheck(attempt);

        filterChain.doFilter(request, response);
    }

    String getIdentifier(HttpServletRequest request) {
        String email = request.getParameter("email");
        String remoteAddr = request.getRemoteAddr();
        return (email != null ? email : "unknown") + ":" + remoteAddr;
    }

    public void recordFailure(String identifier) {
        // Not needed - rate limiting handled in filter
    }

    public void recordSuccess(String identifier) {
        // Not needed - rate limiting handled in filter
        loginAttemptService.clearRecord(identifier);
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public int getLockoutDurationMinutes() {
        return lockoutDurationMinutes;
    }
}
