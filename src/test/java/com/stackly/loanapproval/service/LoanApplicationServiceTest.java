package com.stackly.loanapproval.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stackly.loanapproval.dto.ManualDecisionRequest;
import com.stackly.loanapproval.dto.SubmitLoanApplicationRequest;
import com.stackly.loanapproval.dto.VerificationRequest;
import com.stackly.loanapproval.exception.IdempotencyConflictException;
import com.stackly.loanapproval.exception.InvalidWorkflowTransitionException;
import com.stackly.loanapproval.model.DecisionOutcome;
import com.stackly.loanapproval.model.LoanStatus;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LoanApplicationServiceTest {

    @Autowired
    private LoanApplicationService loanApplicationService;

    @Test
    void submitIsIdempotentForSameKeyAndPayload() {
        SubmitLoanApplicationRequest request = request("idempotent@example.com", 760, "40000", "120000", 10000);

        var first = loanApplicationService.submit(request, "same-key");
        var second = loanApplicationService.submit(request, "same-key");

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(second.getStatus()).isEqualTo(LoanStatus.SUBMITTED);
    }

    @Test
    void duplicatePayloadWithDifferentKeyIsRejected() {
        SubmitLoanApplicationRequest request = request("duplicate@example.com", 700, "50000", "100000", 10000);
        loanApplicationService.submit(request, "duplicate-key-1");

        assertThatThrownBy(() -> loanApplicationService.submit(request, "duplicate-key-2"))
                .isInstanceOf(IdempotencyConflictException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void lowRiskApplicationCanBeAutomaticallyApproved() {
        var application = loanApplicationService.submit(
                request("approve@example.com", 780, "30000", "120000", 10000),
                "approve-key");

        loanApplicationService.verify(application.getId(), new VerificationRequest(true, true, "documents matched"));
        loanApplicationService.moveToRiskAssessment(application.getId());
        var decided = loanApplicationService.assessRisk(application.getId());

        assertThat(decided.getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(decided.getApproval().getOutcome()).isEqualTo(DecisionOutcome.APPROVED);
        assertThat(loanApplicationService.auditLogs(application.getId())).hasSize(4);
    }

    @Test
    void mediumRiskApplicationRequiresManualDecision() {
        var application = loanApplicationService.submit(
                request("manual@example.com", 670, "60000", "100000", 25000),
                "manual-key");

        loanApplicationService.verify(application.getId(), new VerificationRequest(true, true, null));
        loanApplicationService.moveToRiskAssessment(application.getId());
        var reviewed = loanApplicationService.assessRisk(application.getId());

        assertThat(reviewed.getStatus()).isEqualTo(LoanStatus.MANUAL_REVIEW);

        var finalDecision = loanApplicationService.manualDecision(
                application.getId(),
                new ManualDecisionRequest(DecisionOutcome.APPROVED, "Compensating savings verified"));

        assertThat(finalDecision.getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(finalDecision.getApproval().getOutcome()).isEqualTo(DecisionOutcome.APPROVED);
    }

    @Test
    void invalidTransitionIsRejected() {
        var application = loanApplicationService.submit(
                request("invalid@example.com", 780, "30000", "120000", 10000),
                "invalid-key");

        assertThatThrownBy(() -> loanApplicationService.assessRisk(application.getId()))
                .isInstanceOf(InvalidWorkflowTransitionException.class)
                .hasMessageContaining("requires RISK_ASSESSMENT");
    }

    private SubmitLoanApplicationRequest request(
            String email,
            int creditScore,
            String requestedAmount,
            String annualIncome,
            int existingDebt) {
        return new SubmitLoanApplicationRequest(
                "Test Applicant",
                email,
                new BigDecimal(requestedAmount),
                new BigDecimal(annualIncome),
                creditScore,
                existingDebt
        );
    }
}
