package com.example.authservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generates and verifies one-time passwords for account verification.
 * OTPs are kept in memory only; there is no email/SMS provider, so the
 * code is written to the application log.
 */
@Slf4j
@Service
public class OtpService {

    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, OtpEntry> otps = new ConcurrentHashMap<>();

    private final int length;
    private final long expiryMinutes;

    public OtpService(@Value("${app.otp.length}") int length,
                      @Value("${app.otp.expiry-minutes}") long expiryMinutes) {
        this.length = length;
        this.expiryMinutes = expiryMinutes;
    }

    public String generate(String username) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(random.nextInt(10));
        }
        otps.put(username, new OtpEntry(code.toString(), Instant.now().plusSeconds(expiryMinutes * 60), 0));

        log.info("OTP for user '{}' is {} (valid for {} minutes)", username, code, expiryMinutes);
        return code.toString();
    }

    /**
     * @return true if the OTP matches and has not expired. A successful check consumes the OTP.
     */
    public boolean verify(String username, String otp) {
        OtpEntry entry = otps.get(username);
        if (entry == null) {
            return false;
        }
        if (entry.expiresAt().isBefore(Instant.now()) || entry.attempts() >= MAX_ATTEMPTS) {
            otps.remove(username);
            return false;
        }

        boolean matches = MessageDigest.isEqual(
                entry.code().getBytes(StandardCharsets.UTF_8), otp.getBytes(StandardCharsets.UTF_8));
        if (matches) {
            otps.remove(username);
        } else {
            otps.put(username, new OtpEntry(entry.code(), entry.expiresAt(), entry.attempts() + 1));
        }
        return matches;
    }

    public long getExpiryMinutes() {
        return expiryMinutes;
    }

    @Scheduled(fixedDelayString = "PT5M")
    public void removeExpired() {
        Instant now = Instant.now();
        otps.values().removeIf(entry -> entry.expiresAt().isBefore(now));
    }

    private record OtpEntry(String code, Instant expiresAt, int attempts) {
    }
}
