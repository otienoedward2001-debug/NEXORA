package com.nexora.security;

import com.nexora.security.LoginAttemptEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttemptEntity, Long> {

    /** Find active login attempt by identifier (not locked out yet), using pessimistic locking. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LoginAttemptEntity> findByIdentifier(String identifier);

    /** Increment attempt count atomically and check if locked. */
    @Modifying
    @Query("UPDATE LoginAttemptEntity la SET la.attemptCount = la.attemptCount + 1, la.lastAttemptAt = :now WHERE la.identifier = :identifier")
    int incrementAttempt(@Param("identifier") String identifier, @Param("now") Instant now);

    /** Set lock timeout for an identifier. */
    @Modifying
    @Query("UPDATE LoginAttemptEntity la SET la.lockedUntil = :lockoutUntil WHERE la.identifier = :identifier")
    void setLock(@Param("identifier") String identifier, @Param("lockoutUntil") Instant lockoutUntil);

    /** Clear failure record on successful login. */
    @Modifying
    @Query("DELETE FROM LoginAttemptEntity la WHERE la.identifier = :identifier")
    void clearRecord(@Param("identifier") String identifier);
}
