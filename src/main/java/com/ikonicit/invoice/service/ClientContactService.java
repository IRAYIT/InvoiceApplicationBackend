package com.ikonicit.invoice.service;

import com.ikonicit.invoice.dto.ClientContactDTO;

import java.util.List;

public interface ClientContactService {

    List<ClientContactDTO> getByClientId(Long clientId);

    ClientContactDTO create(Long clientId, ClientContactDTO dto);

    ClientContactDTO update(Long contactId, ClientContactDTO dto);

    void delete(Long contactId);
}