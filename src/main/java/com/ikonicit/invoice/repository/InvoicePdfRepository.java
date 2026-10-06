package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.InvoicePdf;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvoicePdfRepository
        extends JpaRepository<InvoicePdf, Long> {

    Optional<InvoicePdf> findByInvoice_Id(Long invoiceId);
}