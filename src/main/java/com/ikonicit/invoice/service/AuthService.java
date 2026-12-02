package com.ikonicit.invoice.service;

import com.ikonicit.invoice.dto.RegisterRequest;
import com.ikonicit.invoice.entity.Account;
import com.ikonicit.invoice.entity.OtpPurpose;
import com.ikonicit.invoice.exception.ApiException;
import com.ikonicit.invoice.repository.AccountRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

/** All registration / login / password rules in one place. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final AuthMailService authMailService;
    private final RefreshTokenService refreshTokenService;

    private String dummyHash;

    @PostConstruct
    void init() {
        // used to make "unknown email" take as long as "wrong password"
        dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    // ------------------------------------------------------------------ registration

    @Transactional
    public void register(RegisterRequest req) {
        String email = normalize(req.email());

        String policyError = PasswordPolicy.check(req.password(), email);
        if (policyError != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", policyError);
        }
        // always hash, so timing does not reveal whether the email already exists
        String hash = passwordEncoder.encode(req.password());

        Account existing = accountRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null && existing.isEmailVerified()) {
            LocalDateTime last = existing.getLastNoticeAt();
            if (last == null || last.isBefore(LocalDateTime.now().minusHours(1))) {   // at most one notice per hour
                existing.setLastNoticeAt(LocalDateTime.now());
                accountRepository.save(existing);
                authMailService.sendAlreadyRegistered(existing.getEmail(), existing.getFirstName());
            }
            return;                                  // same reply as a brand-new registration
        }

        Account a = existing != null ? existing : new Account();   // an unverified account is overwritten
        a.setEmail(email);
        a.setFirstName(req.firstName().trim());
        a.setLastName(req.lastName().trim());
        a.setPasswordHash(hash);
        a.setTermsAcceptedAt(LocalDateTime.now());
        Account saved = accountRepository.save(a);

        otpService.issue(saved.getId(), OtpPurpose.EMAIL_VERIFICATION).ifPresent(code ->
                authMailService.sendOtp(saved.getEmail(), saved.getFirstName(),
                        OtpPurpose.EMAIL_VERIFICATION, code));
    }

    @Transactional
    public void verifyEmail(String emailRaw, String code) {
        Account a = accountRepository.findByEmailIgnoreCase(normalize(emailRaw))
                .orElseThrow(AuthService::invalidCode);
        if (a.isEmailVerified()
                || !otpService.verifyAndConsume(a.getId(), OtpPurpose.EMAIL_VERIFICATION, code)) {
            throw invalidCode();
        }
        a.setEmailVerified(true);
        accountRepository.save(a);
    }

    @Transactional
    public void resendVerification(String emailRaw) {
        accountRepository.findByEmailIgnoreCase(normalize(emailRaw))
                .filter(a -> !a.isEmailVerified())
                .ifPresent(a -> otpService.issue(a.getId(), OtpPurpose.EMAIL_VERIFICATION)
                        .ifPresent(code -> authMailService.sendOtp(
                                a.getEmail(), a.getFirstName(), OtpPurpose.EMAIL_VERIFICATION, code)));
    }

    // ------------------------------------------------------------------ login

    // noRollbackFor: the failed-attempt counter must be saved even though we throw
    @Transactional(noRollbackFor = ApiException.class)
    public Account login(String emailRaw, String password) {
        Account a = accountRepository.findByEmailIgnoreCase(normalize(emailRaw)).orElse(null);

        if (a == null) {
            passwordEncoder.matches(password, dummyHash);
            throw badCredentials();
        }
        if (isLocked(a)) {
            passwordEncoder.matches(password, dummyHash);   // same timing as a normal failure
            throw badCredentials();                          // same reply as a wrong password
        }
        if (!passwordEncoder.matches(password, a.getPasswordHash())) {
            registerFailedAttempt(a);
            throw badCredentials();
        }
        if (!a.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address first.");
        }
        a.setFailedLoginAttempts(0);
        a.setLockedUntil(null);
        return accountRepository.save(a);
    }

    // ------------------------------------------------------------------ change password (logged in)

    @Transactional(noRollbackFor = ApiException.class)
    public Account changePassword(Long accountId, String current, String newPassword, String confirm) {
        Account a = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found."));

        if (!newPassword.equals(confirm)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH",
                    "New password and confirmation do not match.");
        }
        String policyError = PasswordPolicy.check(newPassword, a.getEmail());
        if (policyError != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", policyError);
        }

        if (isLocked(a)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_LOCKED",
                    "Too many failed attempts. Try again in a few minutes.");
        }
        if (!passwordEncoder.matches(current, a.getPasswordHash())) {
            registerFailedAttempt(a);     // a stolen access token must not allow unlimited guessing
            throw new ApiException(HttpStatus.BAD_REQUEST, "WRONG_CURRENT_PASSWORD",
                    "Current password is incorrect.");
        }
        if (newPassword.equals(current)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_PASSWORD",
                    "New password must be different from the current one.");
        }

        a.setPasswordHash(passwordEncoder.encode(newPassword));
        a.setFailedLoginAttempts(0);
        a.setPasswordChangedAt(LocalDateTime.now());
        a.setTokenVersion(a.getTokenVersion() + 1);        // kills every access token issued before now
        accountRepository.save(a);

        refreshTokenService.revokeAllForAccount(a.getId());      // logs out every device
        authMailService.sendPasswordChanged(a.getEmail(), a.getFirstName());
        return a;
    }

    @Transactional
    public void logoutAll(Long accountId) {
        Account a = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found."));
        a.setTokenVersion(a.getTokenVersion() + 1);
        accountRepository.save(a);
        refreshTokenService.revokeAllForAccount(accountId);
    }

    // ------------------------------------------------------------------ forgot password (email code)

    @Transactional
    public void forgotPassword(String emailRaw) {
        accountRepository.findByEmailIgnoreCase(normalize(emailRaw)).ifPresent(a -> {
            OtpPurpose purpose = a.isEmailVerified() ? OtpPurpose.PASSWORD_RESET : OtpPurpose.EMAIL_VERIFICATION;
            otpService.issue(a.getId(), purpose).ifPresent(code ->
                    authMailService.sendOtp(a.getEmail(), a.getFirstName(), purpose, code));
        });
    }

    @Transactional
    public void resetPassword(String emailRaw, String code, String newPassword, String confirm) {
        String email = normalize(emailRaw);

        // validate everything cheap BEFORE spending the code
        if (!newPassword.equals(confirm)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH",
                    "New password and confirmation do not match.");
        }
        String policyError = PasswordPolicy.check(newPassword, email);
        if (policyError != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", policyError);
        }

        Account a = accountRepository.findByEmailIgnoreCase(email).orElseThrow(AuthService::invalidCode);
        // for a never-verified account, proving inbox ownership also verifies it
        OtpPurpose purpose = a.isEmailVerified() ? OtpPurpose.PASSWORD_RESET : OtpPurpose.EMAIL_VERIFICATION;
        if (!otpService.verifyAndConsume(a.getId(), purpose, code)) {
            throw invalidCode();
        }

        a.setEmailVerified(true);
        a.setPasswordHash(passwordEncoder.encode(newPassword));
        a.setFailedLoginAttempts(0);
        a.setLockedUntil(null);
        a.setPasswordChangedAt(LocalDateTime.now());
        a.setTokenVersion(a.getTokenVersion() + 1);
        accountRepository.save(a);

        refreshTokenService.revokeAllForAccount(a.getId());
        authMailService.sendPasswordChanged(a.getEmail(), a.getFirstName());
    }

    // ------------------------------------------------------------------ helpers

    private boolean isLocked(Account a) {
        return a.getLockedUntil() != null && a.getLockedUntil().isAfter(LocalDateTime.now());
    }

    private void registerFailedAttempt(Account a) {
        int attempts = a.getFailedLoginAttempts() + 1;
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            a.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            attempts = 0;
        }
        a.setFailedLoginAttempts(attempts);
        accountRepository.save(a);
    }

    private static ApiException badCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Invalid email or password, or the account is temporarily locked.");
    }

    private static ApiException invalidCode() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CODE", "The code is invalid or has expired.");
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}