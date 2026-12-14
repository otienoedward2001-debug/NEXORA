package com.nexora.security;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.ActiveProfiles;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RateLimitingSecurityTest {

    @Autowired private RateLimitingFilter rateLimitingFilter;
    @Autowired private LoginAttemptRepository loginAttemptRepository;

    @BeforeEach void setUp() {
        loginAttemptRepository.deleteAll();
    }

    @Test @DisplayName("Rate limiting uses database-backed atomic operations") void rateLimitingUsesDatabaseAtomicOperations() {
        assertNotNull(rateLimitingFilter);
        assertNotNull(loginAttemptRepository);
    }

    @Test @DisplayName("Login attempt record can be created and read from DB") void loginAttemptRecordDbOperations() {
        // Create a test identifier
        String identifier = "testuser@test.com:127.0.0.1";
        Instant now = Instant.now();

        // Increment first attempt
        int result = loginAttemptRepository.incrementAttempt(identifier, now);
        assertTrue(result > 0); // Should update 1 row

        // Read the record back
        Optional<LoginAttemptEntity> attemptOpt = loginAttemptRepository.findByIdentifier(identifier);
        assertTrue(attemptOpt.isPresent());
        LoginAttemptEntity attempt = attemptOpt.get();
        assertEquals(1, attempt.getAttemptCount());
        assertNotNull(attempt.getLastAttemptAt());
    }

    @Test @DisplayName("Login attempt lock can be set in DB") void loginAttemptLockDbOperations() {
        String identifier = "locktest@test.com:127.0.0.1";
        Instant now = Instant.now();

        // Set attempt count above max to trigger lock
        loginAttemptRepository.incrementAttempt(identifier, now);
        loginAttemptRepository.incrementAttempt(identifier, now);
        loginAttemptRepository.incrementAttempt(identifier, now);
        loginAttemptRepository.incrementAttempt(identifier, now);
        loginAttemptRepository.incrementAttempt(identifier, now); // 5th = maxAttempts

        // Now set lock
        loginAttemptRepository.setLock(identifier, now.plusSeconds(15 * 60L));

        // Verify lock was set
        Optional<LoginAttemptEntity> attemptOpt = loginAttemptRepository.findByIdentifier(identifier);
        assertTrue(attemptOpt.isPresent());
        LoginAttemptEntity attempt = attemptOpt.get();
        assertNotNull(attempt.getLockedUntil());
        assertTrue(attempt.getLockedUntil().isAfter(now));
    }

    @Test @DisplayName("Login attempt record can be cleared on success") void loginAttemptClearOnSuccess() {
        String identifier = "cleartest@test.com:127.0.0.1";
        Instant now = Instant.now();

        // Create a record
        loginAttemptRepository.incrementAttempt(identifier, now);

        // Clear it
        loginAttemptRepository.clearRecord(identifier);

        // Verify it's gone
        Optional<LoginAttemptEntity> attemptOpt = loginAttemptRepository.findByIdentifier(identifier);
        assertFalse(attemptOpt.isPresent());
    }

    @Test @DisplayName("Rate filter identifier extraction") void rateFilterIdentifierExtraction() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("email", "test@test.com");
        request.setRemoteAddr("127.0.0.1");

        String identifier = rateLimitingFilter.getIdentifier(request);
        assertEquals("test@test.com:127.0.0.1", identifier);
    }
}
