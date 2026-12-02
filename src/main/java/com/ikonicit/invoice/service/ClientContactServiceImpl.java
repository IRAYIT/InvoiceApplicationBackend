package com.ikonicit.invoice.service;
import com.ikonicit.invoice.dto.ClientContactDTO;
import com.ikonicit.invoice.config.AccountOwnership;
import com.ikonicit.invoice.config.CurrentUser;
import com.ikonicit.invoice.entity.Client;
import com.ikonicit.invoice.entity.ClientContact;
import com.ikonicit.invoice.exception.ResourceNotFoundException;
import com.ikonicit.invoice.repository.ClientContactRepository;
import com.ikonicit.invoice.repository.ClientRepository;
import com.ikonicit.invoice.service.ClientContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClientContactServiceImpl implements ClientContactService {

    private final ClientContactRepository contactRepository;
    private final ClientRepository clientRepository;

    @Override
    public List<ClientContactDTO> getByClientId(Long clientId) {
        findOwnedClient(clientId);

        return contactRepository.findByClientId(clientId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    public ClientContactDTO create(Long clientId, ClientContactDTO dto) {

        Client client = findOwnedClient(clientId);

        ClientContact contact = new ClientContact();

        contact.setClient(client);
        contact.setFirstName(dto.getFirstName());
        contact.setLastName(dto.getLastName());
        contact.setEmail(dto.getEmail());
        contact.setPhone(dto.getPhone());
        contact.setPhoneMobile(dto.getPhoneMobile());
        contact.setPhoneHome(dto.getPhoneHome());

        return toDTO(contactRepository.save(contact));
    }

    @Override
    public ClientContactDTO update(Long contactId, ClientContactDTO dto) {

        ClientContact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
        AccountOwnership.requireOwnedClient(contact.getClient());

        contact.setFirstName(dto.getFirstName());
        contact.setLastName(dto.getLastName());
        contact.setEmail(dto.getEmail());
        contact.setPhone(dto.getPhone());
        contact.setPhoneMobile(dto.getPhoneMobile());
        contact.setPhoneHome(dto.getPhoneHome());

        return toDTO(contactRepository.save(contact));
    }

    @Override
    public void delete(Long contactId) {

        ClientContact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
        AccountOwnership.requireOwnedClient(contact.getClient());
        contactRepository.delete(contact);
    }

    private Client findOwnedClient(Long clientId) {
        return clientRepository.findByIdAndAccount_IdAndIsActiveTrue(clientId, CurrentUser.accountId())
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
    }

    private ClientContactDTO toDTO(ClientContact contact) {

        ClientContactDTO dto = new ClientContactDTO();

        dto.setId(contact.getId());
        dto.setClientId(contact.getClient().getId());
        dto.setFirstName(contact.getFirstName());
        dto.setLastName(contact.getLastName());
        dto.setEmail(contact.getEmail());
        dto.setPhone(contact.getPhone());
        dto.setPhoneMobile(contact.getPhoneMobile());
        dto.setPhoneHome(contact.getPhoneHome());

        return dto;
    }
}
