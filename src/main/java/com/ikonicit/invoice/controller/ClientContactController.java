package com.ikonicit.invoice.controller;

import com.ikonicit.invoice.dto.ClientContactDTO;
import com.ikonicit.invoice.service.ClientContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/client-contacts")
@RequiredArgsConstructor
@CrossOrigin
public class ClientContactController {

    private final ClientContactService contactService;

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<ClientContactDTO>> getByClientId(
            @PathVariable Long clientId) {

        return ResponseEntity.ok(
                contactService.getByClientId(clientId)
        );
    }

    @PostMapping("/client/{clientId}")
    public ResponseEntity<ClientContactDTO> create(
            @PathVariable Long clientId,
            @RequestBody ClientContactDTO dto) {

        return ResponseEntity.ok(
                contactService.create(clientId, dto)
        );
    }

    @PutMapping("/{contactId}")
    public ResponseEntity<ClientContactDTO> update(
            @PathVariable Long contactId,
            @RequestBody ClientContactDTO dto) {

        return ResponseEntity.ok(
                contactService.update(contactId, dto)
        );
    }

    @DeleteMapping("/{contactId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long contactId) {

        contactService.delete(contactId);

        return ResponseEntity.noContent().build();
    }
}