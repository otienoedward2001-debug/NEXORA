package com.nexora.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    Optional<RefreshToken> findByUserIdAndFamilyId(Long userId, String familyId);

    @Modifying
    @Query("UPDATE RefreshToken rt SET rt.revokedAt = NOW() WHERE rt.familyId = :familyId")
    void revokeFamily(String familyId);
}
