package com.ikonicit.invoice.controller;

import com.ikonicit.invoice.dto.TimeReportRequestDTO;
import com.ikonicit.invoice.dto.TimeReportResponseDTO;
import com.ikonicit.invoice.service.TimeReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/v1/time-reports")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TimeReportController {

    private final TimeReportService timeReportService;

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<TimeReportResponseDTO>> getByClient(@PathVariable Long clientId) {
        return ResponseEntity.ok(timeReportService.getReportsByClient(clientId));
    }

    @PostMapping("/client/{clientId}")
    public ResponseEntity<TimeReportResponseDTO> create(
            @PathVariable Long clientId,
            @RequestBody TimeReportRequestDTO requestDTO) {
        return new ResponseEntity<>(timeReportService.createReport(clientId, requestDTO), HttpStatus.CREATED);
    }

    @PatchMapping("/{reportId}/invoiced")
    public ResponseEntity<TimeReportResponseDTO> toggleInvoiced(
            @PathVariable Long reportId,
            @RequestBody Map<String, Boolean> statusMap) {
        return ResponseEntity.ok(timeReportService.toggleInvoiced(reportId, statusMap.getOrDefault("invoiced", false)));
    }

    @DeleteMapping("/{reportId}")
    public ResponseEntity<Void> delete(@PathVariable Long reportId) {
        timeReportService.deleteReport(reportId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{reportId}")
    public ResponseEntity<TimeReportResponseDTO> update(
            @PathVariable Long reportId,
            @RequestBody TimeReportRequestDTO requestDTO) {
        return ResponseEntity.ok(timeReportService.updateReport(reportId, requestDTO));
    }
}