package com.ikonicit.invoice.service;

import com.ikonicit.invoice.dto.TimeReportRequestDTO;
import com.ikonicit.invoice.dto.TimeReportResponseDTO;
import java.util.List;

public interface TimeReportService {
    List<TimeReportResponseDTO> getReportsByClient(Long clientId);
    TimeReportResponseDTO createReport(Long clientId, TimeReportRequestDTO req);
    TimeReportResponseDTO toggleInvoiced(Long reportId, Boolean invoiced);
    void deleteReport(Long reportId);
    TimeReportResponseDTO updateReport(Long reportId, TimeReportRequestDTO req);
}