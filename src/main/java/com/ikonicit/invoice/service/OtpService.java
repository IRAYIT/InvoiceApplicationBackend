package com.ikonicit.invoice.service;

import com.ikonicit.invoice.entity.OtpCode;
import com.ikonicit.invoice.entity.OtpPurpose;
import com.ikonicit.invoice.repository.OtpCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;

/** 6-digit email codes: stored as a keyed hash, limited lifetime, limited guesses, limited requests. */
@Service
@RequiredArgsConstructor
public class OtpService {

    private final OtpCodeRepository repo;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.otp.secret}")                     private String secret;
    @Value("${app.otp.ttl-minutes:10}")             private long ttlMinutes;
    @Value("${app.otp.max-attempts:5}")             private int maxAttempts;
    @Value("${app.otp.resend-cooldown-seconds:60}") private long cooldownSeconds;
    @Value("${app.otp.max-per-hour:3}")             private int maxPerHour;
    @Value("${app.otp.max-per-day:6}")              private int maxPerDay;

    /** Returns the plain code to email, or empty if the request is throttled. */
    @Transactional
    public Optional<String> issue(Long accountId, OtpPurpose purpose) {
        Instant now = Instant.now();

        Optional<OtpCode> last = repo.findFirstByAccountIdAndPurposeOrderByCreatedAtDesc(accountId, purpose);
        if (last.isPresent() && last.get().getCreatedAt().plusSeconds(cooldownSeconds).isAfter(now)) {
            return Optional.empty();
        }
        if (repo.countByAccountIdAndPurposeAndCreatedAtAfter(
                accountId, purpose, now.minus(1, ChronoUnit.HOURS)) >= maxPerHour) {
            return Optional.empty();
        }
        if (repo.countByAccountIdAndPurposeAndCreatedAtAfter(
                accountId, purpose, now.minus(24, ChronoUnit.HOURS)) >= maxPerDay) {
            return Optional.empty();
        }

        repo.invalidateActive(accountId, purpose);

        String code = String.format("%06d", random.nextInt(1_000_000));
        OtpCode otp = new OtpCode();
        otp.setAccountId(accountId);
        otp.setPurpose(purpose);
        otp.setCodeHash(hash(accountId, purpose, code));
        otp.setExpiresAt(now.plus(ttlMinutes, ChronoUnit.MINUTES));
        repo.save(otp);
        return Optional.of(code);
    }

    /**
     * REQUIRES_NEW so a wrong guess is still counted even when the caller
     * throws and rolls its own transaction back.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean verifyAndConsume(Long accountId, OtpPurpose purpose, String code) {
        Optional<OtpCode> found =
                repo.findFirstByAccountIdAndPurposeAndConsumedFalseOrderByCreatedAtDesc(accountId, purpose);
        if (found.isEmpty()) {
            return false;
        }

        OtpCode otp = found.get();
        if (otp.getExpiresAt().isBefore(Instant.now()) || otp.getAttempts() >= maxAttempts) {
            otp.setConsumed(true);
            return false;
        }

        otp.setAttempts(otp.getAttempts() + 1);
        boolean match = MessageDigest.isEqual(
                otp.getCodeHash().getBytes(StandardCharsets.UTF_8),
                hash(accountId, purpose, code == null ? "" : code.trim()).getBytes(StandardCharsets.UTF_8));

        if (match || otp.getAttempts() >= maxAttempts) {
            otp.setConsumed(true);
        }
        return match;
    }

    private String hash(Long accountId, OtpPurpose purpose, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] d = mac.doFinal((accountId + ":" + purpose + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}