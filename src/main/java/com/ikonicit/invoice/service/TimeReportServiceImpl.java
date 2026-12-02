package com.ikonicit.invoice.service;

import com.ikonicit.invoice.dto.TimeReportRequestDTO;
import com.ikonicit.invoice.dto.TimeReportResponseDTO;
import com.ikonicit.invoice.config.AccountOwnership;
import com.ikonicit.invoice.config.CurrentUser;
import com.ikonicit.invoice.entity.Client;
import com.ikonicit.invoice.entity.TimeReport;
import com.ikonicit.invoice.exception.ResourceNotFoundException;
import com.ikonicit.invoice.repository.ClientRepository;
import com.ikonicit.invoice.repository.TimeReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TimeReportServiceImpl implements TimeReportService {

    private final TimeReportRepository timeReportRepository;
    private final ClientRepository clientRepository;

    @Override
    public List<TimeReportResponseDTO> getReportsByClient(Long clientId) {
        findOwnedClient(clientId);
        return timeReportRepository.findByClientIdOrderByCreatedAtDesc(clientId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TimeReportResponseDTO createReport(Long clientId, TimeReportRequestDTO req) {
        Client client = findOwnedClient(clientId);

        TimeReport report = TimeReport.builder()
                .client(client)
                .note(req.getNote())
                .productService(req.getProductService())
                .todoItem(req.getTodoItem())
                .hours(req.getHours() != null ? req.getHours() : 0.0)
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .invoiced(req.getInvoiced() != null ? req.getInvoiced() : false)
                .assignedTo(req.getAssignedTo() != null ? req.getAssignedTo() : "Everybody")
                .reportDate(req.getReportDate())
                .build();

        return toResponse(timeReportRepository.save(report));
    }

    @Override
    @Transactional
    public TimeReportResponseDTO toggleInvoiced(Long reportId, Boolean invoiced) {
        TimeReport report = timeReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Time report not found"));
        AccountOwnership.requireOwnedClient(report.getClient());
        report.setInvoiced(invoiced);
        return toResponse(timeReportRepository.save(report));
    }

    @Override
    @Transactional
    public void deleteReport(Long reportId) {
        TimeReport report = timeReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Time report not found"));
        AccountOwnership.requireOwnedClient(report.getClient());
        timeReportRepository.delete(report);
    }

    @Override
    @Transactional
    public TimeReportResponseDTO updateReport(Long reportId, TimeReportRequestDTO req) {
        TimeReport report = timeReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Time report not found"));
        AccountOwnership.requireOwnedClient(report.getClient());

        if (req.getNote() != null) report.setNote(req.getNote());
        if (req.getProductService() != null) report.setProductService(req.getProductService());
        if (req.getTodoItem() != null) report.setTodoItem(req.getTodoItem());
        if (req.getHours() != null) report.setHours(req.getHours());
        if (req.getStartTime() != null) report.setStartTime(req.getStartTime());
        if (req.getEndTime() != null) report.setEndTime(req.getEndTime());
        if (req.getInvoiced() != null) report.setInvoiced(req.getInvoiced());
        if (req.getAssignedTo() != null) report.setAssignedTo(req.getAssignedTo());
        if (req.getReportDate() != null) report.setReportDate(req.getReportDate());

        return toResponse(timeReportRepository.save(report));
    }

    private Client findOwnedClient(Long clientId) {
        return clientRepository.findByIdAndAccount_IdAndIsActiveTrue(clientId, CurrentUser.accountId())
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
    }

    private TimeReportResponseDTO toResponse(TimeReport t) {
        return TimeReportResponseDTO.builder()
                .id(t.getId())
                .clientId(t.getClient() != null ? t.getClient().getId() : null)
                .note(t.getNote())
                .productService(t.getProductService())
                .todoItem(t.getTodoItem())
                .hours(t.getHours())
                .startTime(t.getStartTime())
                .endTime(t.getEndTime())
                .invoiced(t.getInvoiced())
                .assignedTo(t.getAssignedTo())
                .reportDate(t.getReportDate())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}