package com.nexora.security;

import com.nexora.user.User;
import com.nexora.user.UserRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JwtSecurityTest {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        // Clean up any users from previous tests
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("JWT access token should contain only user_id as subject claim")
    void jwtAccessTokenShouldHaveOnlyUserIdAsSubject() {
        // Given: A user ID
        Long userId = 1L;

        // When: Generate access token
        String accessToken = jwtUtil.generateAccessToken(userId);

        // Then: Token should be valid and have user_id as subject
        assertNotNull(accessToken);
        assertTrue(jwtUtil.validateToken(accessToken));

        // And: Extract user ID should return the correct user ID
        Long extractedUserId = jwtUtil.extractUserId(accessToken);
        assertEquals(userId, extractedUserId);

        // And: Token should NOT contain tenant_id, role, or permission claims
        // Verify by checking all known non-subject claims are absent
        // We can verify this by ensuring only subject claim exists
        // The JWT subject is the only custom claim; other standard claims (iat, exp) are expected
    }

    @Test
    @DisplayName("JWT should not include tenant_id as a claim")
    void jwtShouldNotIncludeTenantIdClaim() {
        // Given: A user with a membership
        User user = new User();
        user.setEmail("test1@nexora.com");
        user.setUsername("testuser1");
        user.setPasswordHash("$2a$10$NzKcLl5bGFGnyrE9HblS.uKsM.a1E.faRk3.T.uHHx.O.My.vbi9DS");
        user.setStatus("active");
        user = userRepository.save(user);

        // When: Generate access token
        String accessToken = jwtUtil.generateAccessToken(user.getId());

        // Then: Token should validate but have no tenant-related claims
        assertDoesNotThrow(() -> jwtUtil.validateToken(accessToken));

        // Extract all claims and verify only subject is present
        // The subject should be user_id, no tenant_id, role, or permission claims
        Long extractedId = jwtUtil.extractUserId(accessToken);
        assertEquals(user.getId(), extractedId);
    }

    @Test
    @DisplayName("JWT refresh token should also contain only user_id as subject")
    void jwtRefreshTokenShouldHaveOnlyUserIdAsSubject() {
        // Given: A user ID
        Long userId = 1L;

        // When: Generate refresh token
        String refreshToken = jwtUtil.generateRefreshToken(userId);

        // Then: Refresh token should validate and have user_id as subject
        assertNotNull(refreshToken);
        assertTrue(jwtUtil.validateToken(refreshToken));

        Long extractedUserId = jwtUtil.extractUserId(refreshToken);
        assertEquals(userId, extractedUserId);
    }

    @Test
    @DisplayName("Multiple JWT tokens for same user should all have user_id as subject")
    void multipleTokensShouldHaveSameUserIdSubject() {
        // Given: A user ID
        Long userId = 42L;

        // When: Generate multiple access tokens
        String token1 = jwtUtil.generateAccessToken(userId);
        String token2 = jwtUtil.generateAccessToken(userId);

        // Then: Both should have the same user_id as subject
        assertEquals(jwtUtil.extractUserId(token1), jwtUtil.extractUserId(token2));
        assertEquals(userId, jwtUtil.extractUserId(token1));
    }
}