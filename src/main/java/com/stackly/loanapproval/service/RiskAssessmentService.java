package com.stackly.loanapproval.service;

import com.stackly.loanapproval.model.DecisionOutcome;
import com.stackly.loanapproval.model.LoanApplication;
import com.stackly.loanapproval.model.RiskLevel;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class RiskAssessmentService {

    public RiskDecision assess(LoanApplication application) {
        BigDecimal debtToIncome = BigDecimal.valueOf(application.getExistingDebt())
                .divide(application.getAnnualIncome(), 4, RoundingMode.HALF_UP);
        BigDecimal loanToIncome = application.getRequestedAmount()
                .divide(application.getAnnualIncome(), 4, RoundingMode.HALF_UP);

        if (application.getCreditScore() < 580 || debtToIncome.compareTo(BigDecimal.valueOf(0.55)) > 0) {
            return new RiskDecision(RiskLevel.HIGH, DecisionOutcome.REJECTED,
                    "Rejected: credit score or debt-to-income ratio exceeds risk threshold");
        }

        if (application.getCreditScore() >= 720
                && loanToIncome.compareTo(BigDecimal.valueOf(0.40)) <= 0
                && debtToIncome.compareTo(BigDecimal.valueOf(0.35)) <= 0) {
            return new RiskDecision(RiskLevel.LOW, DecisionOutcome.APPROVED,
                    "Approved: strong credit profile and affordable requested amount");
        }

        if (application.getCreditScore() >= 650
                && loanToIncome.compareTo(BigDecimal.valueOf(0.70)) <= 0
                && debtToIncome.compareTo(BigDecimal.valueOf(0.45)) <= 0) {
            return new RiskDecision(RiskLevel.MEDIUM, DecisionOutcome.MANUAL_REVIEW,
                    "Manual review: acceptable profile with moderate risk indicators");
        }

        return new RiskDecision(RiskLevel.HIGH, DecisionOutcome.REJECTED,
                "Rejected: requested amount is too high for the applicant profile");
    }
}
