package com.ikonicit.invoice.config;

import com.ikonicit.invoice.entity.Client;
import com.ikonicit.invoice.exception.ResourceNotFoundException;

public final class AccountOwnership {

    private AccountOwnership() {
    }

    public static Client requireOwnedClient(Client client) {
        if (client == null
                || client.getAccount() == null
                || !CurrentUser.accountId().equals(client.getAccount().getId())
                || !Boolean.TRUE.equals(client.getIsActive())) {
            throw new ResourceNotFoundException("Client not found");
        }
        return client;
    }
}
