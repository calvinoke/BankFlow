package ug.bankflow.auth.service;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.auth.repository.AuthTokenRepository;

@Service
public class AuthTokenCleanupService {

    private static final Logger log =
            LoggerFactory.getLogger(AuthTokenCleanupService.class);

    private final AuthTokenRepository tokenRepository;

    public AuthTokenCleanupService(
            AuthTokenRepository tokenRepository) {

        this.tokenRepository = tokenRepository;
    }

    /**
     * Deletes expired and consumed authentication tokens.
     * Runs every day at 2:00 AM Uganda time.
     */
    @Scheduled(
            cron = "0 0 2 * * *",
            zone = "Africa/Kampala")
    @Transactional
    public void cleanupAuthTokens() {

        int deletedCount =
                tokenRepository.deleteExpiredAndConsumedTokens(
                        Instant.now());

        if (deletedCount > 0) {
            log.info(
                    "Authentication token cleanup completed. Deleted {} expired or consumed tokens.",
                    deletedCount);
        } else {
            log.info(
                    "Authentication token cleanup completed. No expired or consumed tokens found.");
        }
    }
}
