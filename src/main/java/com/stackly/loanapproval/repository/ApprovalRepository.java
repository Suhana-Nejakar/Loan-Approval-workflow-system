package com.stackly.loanapproval.repository;

import com.stackly.loanapproval.model.Approval;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {
}
