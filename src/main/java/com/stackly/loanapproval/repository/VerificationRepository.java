package com.stackly.loanapproval.repository;

import com.stackly.loanapproval.model.Verification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationRepository extends JpaRepository<Verification, Long> {
}
