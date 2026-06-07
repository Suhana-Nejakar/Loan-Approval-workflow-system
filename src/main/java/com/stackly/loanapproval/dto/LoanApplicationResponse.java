package com.stackly.loanapproval.dto;

import com.stackly.loanapproval.model.DecisionOutcome;
import com.stackly.loanapproval.model.LoanApplication;
import com.stackly.loanapproval.model.LoanStatus;
import com.stackly.loanapproval.model.RiskLevel;
import com.stackly.loanapproval.model.VerificationStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record LoanApplicationResponse(
        Long id,
        String applicantName,
        String applicantEmail,
        BigDecimal requestedAmount,
        BigDecimal annualIncome,
        Integer creditScore,
        Integer existingDebt,
        LoanStatus status,
        RiskLevel riskLevel,
        String decisionReason,
        VerificationStatus verificationStatus,
        DecisionOutcome approvalOutcome,
        Instant createdAt,
        Instant updatedAt,
        Long version
) {
    public static LoanApplicationResponse from(LoanApplication application) {
        var verificationStatus = application.getVerification() == null ? null : application.getVerification().getStatus();
        var approvalOutcome = application.getApproval() == null ? null : application.getApproval().getOutcome();
        return new LoanApplicationResponse(
                application.getId(),
                application.getApplicantName(),
                application.getApplicantEmail(),
                application.getRequestedAmount(),
                application.getAnnualIncome(),
                application.getCreditScore(),
                application.getExistingDebt(),
                application.getStatus(),
                application.getRiskLevel(),
                application.getDecisionReason(),
                verificationStatus,
                approvalOutcome,
                application.getCreatedAt(),
                application.getUpdatedAt(),
                application.getVersion()
        );
    }
}
