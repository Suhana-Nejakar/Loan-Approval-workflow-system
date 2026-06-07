package com.stackly.loanapproval.service;

import com.stackly.loanapproval.model.AuditLog;
import com.stackly.loanapproval.model.LoanStatus;
import com.stackly.loanapproval.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(Long applicationId, LoanStatus from, LoanStatus to, String message, String actor) {
        auditLogRepository.save(new AuditLog(applicationId, from, to, message, actor));
    }
}
