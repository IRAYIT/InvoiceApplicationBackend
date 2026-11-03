package com.ikonicit.invoice.dto;

import com.ikonicit.invoice.entity.Account;

public record AuthResponse(String token, Long accountId, String email, String firstName, String lastName) {

    public static AuthResponse of(Account a, String token) {
        return new AuthResponse(token, a.getId(), a.getEmail(), a.getFirstName(), a.getLastName());
    }
}