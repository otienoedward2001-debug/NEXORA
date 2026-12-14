package com.nexora.security;

import com.nexora.security.LoginAttemptEntity;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

@Service
public class LoginAttemptService {

    @Autowired
    private LoginAttemptRepository loginAttemptRepository;

    @Autowired
    private RateLimitingFilter rateLimitingFilter;

    /** Find existing attempt with pessimistic lock, or create new one - all within a transaction. */
    @Transactional
    public LoginAttemptEntity findAndLock(String identifier) {
        Optional<LoginAttemptEntity> attemptOpt = loginAttemptRepository.findByIdentifier(identifier);
        if (attemptOpt.isPresent()) {
            return attemptOpt.get();
        }
        // First attempt - create new record
        LoginAttemptEntity newAttempt = new LoginAttemptEntity();
        newAttempt.setIdentifier(identifier);
        newAttempt.setAttemptCount(1);
        newAttempt.setLastAttemptAt(Instant.now());
        return loginAttemptRepository.save(newAttempt);
    }

    /** Increment attempt count and/or set lock, within a transaction. */
    @Transactional
    public void incrementAndCheck(LoginAttemptEntity attempt) {
        if (attempt.getAttemptCount() < rateLimitingFilter.getMaxAttempts()) {
            attempt.setAttemptCount(attempt.getAttemptCount() + 1);
            attempt.setLastAttemptAt(Instant.now());
            loginAttemptRepository.save(attempt);
        } else {
            // Set lock timeout
            loginAttemptRepository.setLock(attempt.getIdentifier(), Instant.now().plusSeconds(rateLimitingFilter.getLockoutDurationMinutes() * 60L));
        }
    }

    /** Clear failure record on successful login. */
    @Transactional
    public void clearRecord(String identifier) {
        loginAttemptRepository.clearRecord(identifier);
    }

    public int getMaxAttempts() {
        return rateLimitingFilter.getMaxAttempts();
    }

    public int getLockoutDurationMinutes() {
        return rateLimitingFilter.getLockoutDurationMinutes();
    }
}
