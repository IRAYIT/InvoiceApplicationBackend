package com.ikonicit.invoice.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Setter
@Builder
public class TimeReportResponseDTO {
    private Long id;
    private Long clientId;
    private String note;
    private String productService;
    private String todoItem;
    private Double hours;
    private LocalTime startTime;
    private LocalTime endTime;
    private Boolean invoiced;
    private String assignedTo;
    private LocalDate reportDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}