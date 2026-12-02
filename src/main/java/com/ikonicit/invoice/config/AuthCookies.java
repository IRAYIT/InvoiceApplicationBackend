package com.ikonicit.invoice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Builds the HttpOnly refresh-token cookie (JavaScript cannot read it). */
@Component
public class AuthCookies {

    public static final String NAME = "rt";

    @Value("${app.cookie.secure:true}")   private boolean secure;
    @Value("${app.cookie.same-site:Lax}") private String sameSite;
    @Value("${app.jwt.refresh-days:14}")  private long refreshDays;

    public String create(String rawToken) {
        return build(rawToken, Duration.ofDays(refreshDays));
    }

    public String clear() {
        return build("", Duration.ZERO);
    }

    private String build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/api/auth")          // the browser only sends it to the auth endpoints
                .maxAge(maxAge)
                .build()
                .toString();
    }
}