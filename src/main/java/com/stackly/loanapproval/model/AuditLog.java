package com.stackly.loanapproval.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
        name = "audit_logs",
        indexes = @Index(name = "idx_audit_application_created", columnList = "loanApplicationId,createdAt")
)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long loanApplicationId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private LoanStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoanStatus toStatus;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 80)
    private String actor;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public AuditLog() {
    }

    public AuditLog(Long loanApplicationId, LoanStatus fromStatus, LoanStatus toStatus, String message, String actor) {
        this.loanApplicationId = loanApplicationId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.message = message;
        this.actor = actor;
    }

    public Long getId() {
        return id;
    }

    public Long getLoanApplicationId() {
        return loanApplicationId;
    }

    public LoanStatus getFromStatus() {
        return fromStatus;
    }

    public LoanStatus getToStatus() {
        return toStatus;
    }

    public String getMessage() {
        return message;
    }

    public String getActor() {
        return actor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
