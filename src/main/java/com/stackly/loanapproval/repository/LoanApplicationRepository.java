package com.stackly.loanapproval.repository;

import com.stackly.loanapproval.model.LoanApplication;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    @Override
    @EntityGraph(attributePaths = {"verification", "approval"})
    List<LoanApplication> findAll();

    @EntityGraph(attributePaths = {"verification", "approval"})
    Optional<LoanApplication> findWithVerificationAndApprovalById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoanApplication l left join fetch l.verification left join fetch l.approval where l.id = :id")
    Optional<LoanApplication> findLockedById(@Param("id") Long id);
}
