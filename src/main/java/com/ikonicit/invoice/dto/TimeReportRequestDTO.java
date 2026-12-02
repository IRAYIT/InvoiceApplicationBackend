package com.ikonicit.invoice.dto;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class TimeReportRequestDTO {
    private String note;
    private String productService;
    private String todoItem;
    private Double hours;
    private LocalTime startTime;
    private LocalTime endTime;
    private Boolean invoiced;
    private String assignedTo;
    private LocalDate reportDate;
}