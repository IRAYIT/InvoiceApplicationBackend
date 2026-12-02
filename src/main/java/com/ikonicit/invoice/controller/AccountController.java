package com.ikonicit.invoice.controller;

import com.ikonicit.invoice.config.AuthCookies;
import com.ikonicit.invoice.config.CurrentUser;
import com.ikonicit.invoice.dto.AuthResponse;
import com.ikonicit.invoice.dto.ChangePasswordRequest;
import com.ikonicit.invoice.entity.Account;
import com.ikonicit.invoice.exception.ApiException;
import com.ikonicit.invoice.repository.AccountRepository;
import com.ikonicit.invoice.service.AuthService;
import com.ikonicit.invoice.service.JwtService;
import com.ikonicit.invoice.service.RefreshTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Endpoints for a logged-in user. They live outside /api/auth on purpose (that path is public). */
@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AccountRepository accountRepository;
    private final AuthCookies cookies;

    @GetMapping("/me")
    public Map<String, Object> me() {
        Account a = accountRepository.findById(CurrentUser.accountId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found."));
        return Map.of(
                "accountId", a.getId(),
                "email", a.getEmail(),
                "firstName", a.getFirstName(),
                "lastName", a.getLastName(),
                "planCode", a.getPlanCode());
    }

    @PostMapping("/change-password")
    public ResponseEntity<AuthResponse> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        Account a = authService.changePassword(
                CurrentUser.accountId(), req.currentPassword(), req.newPassword(), req.confirmPassword());

        // every device was logged out; give THIS device a fresh session
        String raw = refreshTokenService.issue(a.getId());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.create(raw))
                .body(AuthResponse.of(a, jwtService.generate(a)));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll() {
        authService.logoutAll(CurrentUser.accountId());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear())
                .build();
    }
}