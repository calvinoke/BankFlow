package ug.bankflow.auth.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
//import ug.bankflow.auth.service.AuthTokenCleanupService;
import ug.bankflow.auth.repository.AuthTokenRepository;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.security.AuthToken;
import ug.bankflow.auth.user.User;

@SpringBootTest
@Transactional
class AuthTokenCleanupServiceTest {

    @Autowired
    private AuthTokenRepository tokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthTokenCleanupService cleanupService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldDeleteExpiredAndConsumedTokensButKeepValidTokens() {

        // Create an isolated test user.
        User user = new User();
        user.setFullName("Cleanup Test User");
        user.setEmail("cleanup-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash("test-password-hash");

        user = userRepository.saveAndFlush(user);

        Instant now = Instant.now();

        // Expired token: must be deleted.
        AuthToken expiredToken = createToken(
                user,
                now.minusSeconds(3600),
                null);

        // Consumed token: must be deleted.
        AuthToken consumedToken = createToken(
                user,
                now.plusSeconds(3600),
                now.minusSeconds(60));

        // Valid token: must remain.
        AuthToken validToken = createToken(
                user,
                now.plusSeconds(3600),
                null);

        tokenRepository.saveAndFlush(expiredToken);
        tokenRepository.saveAndFlush(consumedToken);
        tokenRepository.saveAndFlush(validToken);

        Long expiredId = expiredToken.getId();
        Long consumedId = consumedToken.getId();
        Long validId = validToken.getId();

        // Execute cleanup.
        cleanupService.cleanupAuthTokens();

        // Clear cached entities before checking database state.
        entityManager.flush();
        entityManager.clear();

        assertFalse(tokenRepository.existsById(expiredId));
        assertFalse(tokenRepository.existsById(consumedId));
        assertTrue(tokenRepository.existsById(validId));
    }

    private AuthToken createToken(
            User user,
            Instant expiresAt,
            Instant consumedAt) {

        AuthToken token = new AuthToken();

        token.setUser(user);
        token.setTokenHash(
                UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", ""));
        token.setTokenType("REFRESH");
        token.setExpiresAt(expiresAt);
        token.setConsumedAt(consumedAt);

        return token;
    }
}
