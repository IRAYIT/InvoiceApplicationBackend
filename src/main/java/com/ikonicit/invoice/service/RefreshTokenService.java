package com.ikonicit.invoice.service;

import com.ikonicit.invoice.entity.RefreshToken;
import com.ikonicit.invoice.exception.InvalidRefreshTokenException;
import com.ikonicit.invoice.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/** Long-lived login tokens: stored hashed, rotated on every use, revoked as a family if one is replayed. */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    public record Rotated(Long accountId, String rawToken) {
    }

    private final RefreshTokenRepository repo;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.jwt.refresh-days:14}")
    private long refreshDays;

    /** Called on login. Returns the RAW token for the cookie. */
    @Transactional
    public String issue(Long accountId) {
        return create(accountId, UUID.randomUUID().toString());
    }

    /** Validates and revokes the presented token, returns a new one in the same family. */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotated rotate(String rawToken) {
        RefreshToken t = repo.findByTokenHash(sha256(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        if (t.isRevoked()) {                         // a used token came back: possible theft
            repo.revokeFamily(t.getFamilyId());       // kill every token from this login
            throw new InvalidRefreshTokenException();
        }
        if (t.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidRefreshTokenException();
        }
        t.setRevoked(true);
        return new Rotated(t.getAccountId(), create(t.getAccountId(), t.getFamilyId()));
    }

    @Transactional
    public void revoke(String rawToken) {
        repo.findByTokenHash(sha256(rawToken))
                .ifPresent(t -> repo.revokeFamily(t.getFamilyId()));
    }

    @Transactional
    public void revokeAllForAccount(Long accountId) {
        repo.revokeAllForAccount(accountId);
    }

    private String create(Long accountId, String familyId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken t = new RefreshToken();
        t.setAccountId(accountId);
        t.setFamilyId(familyId);
        t.setTokenHash(sha256(raw));
        t.setExpiresAt(Instant.now().plus(refreshDays, ChronoUnit.DAYS));
        repo.save(t);
        return raw;
    }

    private static String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}