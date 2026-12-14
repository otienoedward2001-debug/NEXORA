package com.nexora.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Argon2PasswordEncoder Tests")
class Argon2PasswordEncoderTest {

    private final Argon2PasswordEncoder encoder = new Argon2PasswordEncoder();

    @Test
    @DisplayName("Should encode and match password correctly")
    void testEncodeAndMatch() {
        String password = "securePassword123";
        String encoded = encoder.encode(password);

        assertNotNull(encoded);
        assertNotEquals(password, encoded);
        assertTrue(encoder.matches(password, encoded));
    }

    @Test
    @DisplayName("Should not match wrong password")
    void testNoMatchWrongPassword() {
        String encoded = encoder.encode("correctPassword");
        assertFalse(encoder.matches("wrongPassword", encoded));
    }

    @Test
    @DisplayName("Should produce different hashes for same password")
    void testDifferentHashes() {
        String hash1 = encoder.encode("samePassword");
        String hash2 = encoder.encode("samePassword");
        assertNotEquals(hash1, hash2);
    }

    @Test
    @DisplayName("Should return false for null or invalid encoded password")
    void testInvalidEncodedPassword() {
        assertFalse(encoder.matches("password", null));
        assertFalse(encoder.matches("password", "invalid"));
        assertFalse(encoder.matches("password", ""));
    }
}