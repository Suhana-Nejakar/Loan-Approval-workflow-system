package com.stackly.loanapproval.dto;

import com.stackly.loanapproval.model.AuditLog;
import com.stackly.loanapproval.model.LoanStatus;
import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long loanApplicationId,
        LoanStatus fromStatus,
        LoanStatus toStatus,
        String message,
        String actor,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getLoanApplicationId(),
                log.getFromStatus(),
                log.getToStatus(),
                log.getMessage(),
                log.getActor(),
                log.getCreatedAt()
        );
    }
}
