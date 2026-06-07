package com.stackly.loanapproval.repository;

import com.stackly.loanapproval.model.AuditLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByLoanApplicationIdOrderByCreatedAtAsc(Long loanApplicationId);
}
