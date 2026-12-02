package com.ikonicit.invoice.config;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** The id of the logged-in account for the current request. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long accountId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            throw new AccessDeniedException("Not authenticated");
        }
        return id;
    }
}