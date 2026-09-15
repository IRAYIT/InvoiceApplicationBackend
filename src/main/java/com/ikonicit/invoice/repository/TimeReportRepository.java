package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.TimeReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TimeReportRepository extends JpaRepository<TimeReport, Long> {
    List<TimeReport> findByClientIdOrderByCreatedAtDesc(Long clientId);
}