package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.InvoiceEmailLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceEmailLogRepository
        extends JpaRepository<InvoiceEmailLog, Long> {

    List<InvoiceEmailLog> findTop100ByStatusOrderByCreatedAtAsc(
            String status
    );
}