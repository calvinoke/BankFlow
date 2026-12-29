package ug.bankflow.auth.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ug.bankflow.auth.security.AuthToken;

@Repository
public interface AuthTokenRepository
        extends JpaRepository<AuthToken, Long> {

    Optional<AuthToken> findByTokenHashAndTokenTypeAndConsumedAtIsNull(
            String tokenHash,
            String tokenType);

    List<AuthToken> findByUser_IdAndTokenTypeAndConsumedAtIsNull(
            Long userId,
            String tokenType);

    @Modifying
    @Query("""
            DELETE FROM AuthToken token
            WHERE token.expiresAt <= :now
               OR token.consumedAt IS NOT NULL
            """)
    int deleteExpiredAndConsumedTokens(
            @Param("now") Instant now);
}
