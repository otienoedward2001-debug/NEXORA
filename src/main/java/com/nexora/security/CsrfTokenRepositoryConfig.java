package com.nexora.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Component;

@Component
public class CsrfTokenRepositoryConfig implements CsrfTokenRepository {

    private final CookieCsrfTokenRepository defaultRepository = new CookieCsrfTokenRepository();

    @Override
    public CsrfToken loadToken(HttpServletRequest request) {
        // Try to get the CSRF token from the X-CSRF-TOKEN header first (for JavaScript)
        String headerToken = request.getHeader("X-CSRF-TOKEN");
        if (headerToken != null && !headerToken.isEmpty()) {
            // Use CookieCsrfTokenRepository's method to create CsrfToken from header
            return defaultRepository.loadToken(request);
        }
        // Fall back to cookie-based token
        return defaultRepository.loadToken(request);
    }

    @Override
    public CsrfToken generateToken(HttpServletRequest request) {
        return defaultRepository.generateToken(request);
    }

    @Override
    public void saveToken(CsrfToken csrfToken, HttpServletRequest request, HttpServletResponse response) {
        // Store token in HttpOnly cookie via CookieCsrfTokenRepository
        defaultRepository.saveToken(csrfToken, request, response);

        // Also deliver token via response header (JavaScript reads from here)
        response.setHeader("X-CSRF-TOKEN", csrfToken.getToken());
    }
}
