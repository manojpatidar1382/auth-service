package com.example.authservice.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store of tokens that were logged out before they expired.
 * Entries are only needed until the token's own expiry, after which the
 * JWT validation rejects it anyway, so they are cleaned up periodically.
 */
@Component
public class TokenBlacklist {

    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    public void revoke(String tokenId, Instant expiresAt) {
        revokedTokens.put(tokenId, expiresAt);
    }

    public boolean isRevoked(String tokenId) {
        return revokedTokens.containsKey(tokenId);
    }

    @Scheduled(fixedDelayString = "PT10M")
    public void removeExpiredEntries() {
        Instant now = Instant.now();
        revokedTokens.values().removeIf(expiry -> expiry.isBefore(now));
    }
}
