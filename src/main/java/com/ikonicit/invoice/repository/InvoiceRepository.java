package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByAccount_IdAndIsActiveTrue(Long accountId);

    List<Invoice> findByClient_IdAndAccount_IdAndIsActiveTrue(Long clientId, Long accountId);

    Optional<Invoice> findByIdAndAccount_IdAndIsActiveTrue(Long id, Long accountId);
}