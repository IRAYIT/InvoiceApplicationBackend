package com.ikonicit.invoice.service;

import java.util.Locale;
import java.util.Set;

/** Rules every new password must meet (registration, change, reset). */
public final class PasswordPolicy {

    private static final int MIN_LENGTH = 10;
    private static final int MAX_LENGTH = 128;
    private static final Set<String> COMMON = Set.of(
            "password123", "1234567890", "qwertyuiop", "password1234", "letmein1234", "welcome1234");

    private PasswordPolicy() {
    }

    /** Returns an error message, or null if the password is acceptable. */
    public static String check(String password, String email) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "Password must be at least " + MIN_LENGTH + " characters.";
        }
        if (password.length() > MAX_LENGTH) {
            return "Password is too long (maximum " + MAX_LENGTH + " characters).";
        }
        if (email != null && password.equalsIgnoreCase(email)) {
            return "Password must not be the same as your email address.";
        }
        if (COMMON.contains(password.toLowerCase(Locale.ROOT))) {
            return "This password is too common.";
        }
        return null;
    }
}