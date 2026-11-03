package com.ikonicit.invoice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** A person who can log in. Also the owner of the data (and, later, the subscription). */
@Getter
@Setter
@Entity
@Table(name = "account",
        uniqueConstraints = @UniqueConstraint(name = "uq_account_email", columnNames = "email"))
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;                       // always stored lower-case

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "terms_accepted_at")
    private LocalDateTime termsAcceptedAt;

    @Column(name = "password_changed_at")
    private LocalDateTime passwordChangedAt;

    /** Raised on password change / reset / "log out everywhere": invalidates all access tokens at once. */
    @Column(name = "token_version", nullable = false, columnDefinition = "integer default 0")
    private int tokenVersion = 0;

    /** Throttles the "you already have an account" email. */
    @Column(name = "last_notice_at")
    private LocalDateTime lastNoticeAt;

    @Column(name = "failed_login_attempts", nullable = false, columnDefinition = "integer default 0")
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    /** Reserved for the subscription step later. */
    @Column(name = "plan_code", nullable = false, length = 30, columnDefinition = "varchar(30) default 'FREE'")
    private String planCode = "FREE";

    /** Reserved for per-account invoice numbering later. */
    @Column(name = "invoice_seq", nullable = false, columnDefinition = "integer default 0")
    private int invoiceSeq = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public int nextInvoiceSeq() {
        return ++invoiceSeq;
    }
}