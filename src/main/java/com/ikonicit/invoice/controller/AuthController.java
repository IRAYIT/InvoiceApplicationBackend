package com.ikonicit.invoice.controller;

import com.ikonicit.invoice.config.AuthCookies;
import com.ikonicit.invoice.dto.AuthResponse;
import com.ikonicit.invoice.dto.EmailRequest;
import com.ikonicit.invoice.dto.LoginRequest;
import com.ikonicit.invoice.dto.RegisterRequest;
import com.ikonicit.invoice.dto.ResetPasswordRequest;
import com.ikonicit.invoice.dto.VerifyEmailRequest;
import com.ikonicit.invoice.entity.Account;
import com.ikonicit.invoice.exception.InvalidRefreshTokenException;
import com.ikonicit.invoice.repository.AccountRepository;
import com.ikonicit.invoice.service.AuthService;
import com.ikonicit.invoice.service.JwtService;
import com.ikonicit.invoice.service.RefreshTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Public endpoints: everything under /api/auth can be called without being logged in. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AccountRepository accountRepository;
    private final AuthCookies cookies;

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest req) {
        try {
            authService.register(req);
        } catch (DataIntegrityViolationException e) {
            // two simultaneous registrations of one new email: treat the loser as a normal success
        }
        return ResponseEntity.accepted().body(Map.of(
                "message", "If this address can be registered, a verification code has been sent."));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest req) {
        authService.verifyEmail(req.email(), req.code());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(@Valid @RequestBody EmailRequest req) {
        authService.resendVerification(req.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        Account a = authService.login(req.email(), req.password());
        return session(a, refreshTokenService.issue(a.getId()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = AuthCookies.NAME, required = false) String raw) {
        if (raw == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            RefreshTokenService.Rotated r = refreshTokenService.rotate(raw);
            Account a = accountRepository.findById(r.accountId())
                    .orElseThrow(InvalidRefreshTokenException::new);
            return session(a, r.rawToken());
        } catch (InvalidRefreshTokenException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, cookies.clear())
                    .build();
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = AuthCookies.NAME, required = false) String raw) {
        if (raw != null) {
            refreshTokenService.revoke(raw);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear())
                .build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody EmailRequest req) {
        authService.forgotPassword(req.email());
        return ResponseEntity.accepted().build();       // same reply whether or not the email exists
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req.email(), req.code(), req.newPassword(), req.confirmPassword());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> session(Account a, String rawRefresh) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.create(rawRefresh))
                .body(AuthResponse.of(a, jwtService.generate(a)));
    }
}