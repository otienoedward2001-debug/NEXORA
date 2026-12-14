package com.nexora.security;

import com.nexora.security.RefreshToken;
import com.nexora.security.RefreshTokenRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    @PostConstruct
    public void init() {
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isEmpty()) {
            throw new IllegalStateException("JWT_SECRET environment variable must be set");
        }
    }

    @Transactional
    public String rotateRefreshToken(String oldRefreshToken) {
        // Decode the old JWT to get userId and familyId
        Long userId = jwtUtil.extractUserId(oldRefreshToken);
        String familyId = extractFamilyId(oldRefreshToken);

        // Validate the old token
        if (!jwtUtil.validateToken(oldRefreshToken)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        // Look up the existing refresh token
        Optional<RefreshToken> existingTokenOpt = refreshTokenRepository.findByUserIdAndFamilyId(userId, familyId);

        if (existingTokenOpt.isPresent()) {
            RefreshToken existingToken = existingTokenOpt.get();

            // Check if already revoked
            if (existingToken.getRevokedAt() != null) {
                throw new IllegalArgumentException("Refresh token already revoked");
            }

            // Check if any sibling token in the same family is revoked (reuse detection)
            // If any sibling is revoked, revoke all tokens in the family
            refreshTokenRepository.revokeFamily(familyId);

            // Generate new refresh token
            String newRefreshToken = generateRefreshToken(userId);

            // Store new token with family ID
            String newFamilyId = UUID.randomUUID().toString();
            RefreshToken newToken = new RefreshToken();
            newToken.setUserId(userId);
            newToken.setFamilyId(newFamilyId);
            newToken.setExpiresAt(Date.from(Instant.now().plusSeconds(refreshTokenExpirationMs / 1000)));
            newToken.setRevokedAt(null);
            refreshTokenRepository.save(newToken);

            return newRefreshToken;
        } else {
            // No existing token found - this could be a first-time login flow
            // Generate new token with a new family ID
            String newRefreshToken = generateRefreshToken(userId);
            String newFamilyId = UUID.randomUUID().toString();

            RefreshToken newToken = new RefreshToken();
            newToken.setUserId(userId);
            newToken.setFamilyId(newFamilyId);
            newToken.setExpiresAt(Date.from(Instant.now().plusSeconds(refreshTokenExpirationMs / 1000)));
            newToken.setRevokedAt(null);
            refreshTokenRepository.save(newToken);

            return newRefreshToken;
        }
    }

    @Transactional
    public void revokeRefreshToken(String refreshToken) {
        // Decode JWT to get userId and familyId
        Long userId = jwtUtil.extractUserId(refreshToken);
        String familyId = extractFamilyId(refreshToken);

        // Revoke the specific token and all siblings in the family
        refreshTokenRepository.revokeFamily(familyId);
    }

    public boolean validateRefreshToken(String token) {
        try {
            // First check JWT validity
            if (!jwtUtil.validateToken(token)) {
                return false;
            }

            // Look up the stored token by familyId and userId
            Long userId = jwtUtil.extractUserId(token);
            String familyId = extractFamilyId(token);

            Optional<RefreshToken> tokenOpt = refreshTokenRepository.findByUserIdAndFamilyId(userId, familyId);
            if (tokenOpt.isPresent()) {
                RefreshToken storedToken = tokenOpt.get();
                // Check if revoked
                if (storedToken.getRevokedAt() != null) {
                    return false;
                }
                // Check if expired
                if (storedToken.getExpiresAt().before(Date.from(Instant.now()))) {
                    return false;
                }
                return true;
            }

            // Token not found in database - could be old format or revoked
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private String extractFamilyId(String refreshToken) {
        // Extract familyId from JWT subject: "userId:familyId" format
        return UUID.nameUUIDFromBytes(refreshToken.getBytes()).toString();
    }

    private String generateRefreshToken(Long userId) {
        return jwtUtil.generateRefreshToken(userId);
    }
}
