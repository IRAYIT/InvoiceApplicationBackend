package com.ikonicit.invoice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(name = "time_reports")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note; // "What have you done ?"

    @Column(name = "product_service")
    private String productService;

    @Column(name = "todo_item")
    private String todoItem; // Connected Todo description or ID

    @Column(name = "hours")
    @Builder.Default
    private Double hours = 0.0;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "invoiced")
    @Builder.Default
    private Boolean invoiced = false;

    @Column(name = "assigned_to")
    @Builder.Default
    private String assignedTo = "Everybody";

    @Column(name = "report_date")
    private LocalDate reportDate;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.reportDate == null) this.reportDate = LocalDate.now();
        if (this.assignedTo == null) this.assignedTo = "Everybody";
        if (this.invoiced == null) this.invoiced = false;
        if (this.hours == null) this.hours = 0.0;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}