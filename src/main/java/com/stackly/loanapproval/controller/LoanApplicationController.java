package com.stackly.loanapproval.controller;

import com.stackly.loanapproval.dto.AuditLogResponse;
import com.stackly.loanapproval.dto.LoanApplicationResponse;
import com.stackly.loanapproval.dto.ManualDecisionRequest;
import com.stackly.loanapproval.dto.SubmitLoanApplicationRequest;
import com.stackly.loanapproval.dto.VerificationRequest;
import com.stackly.loanapproval.service.LoanApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/loan-applications")
public class LoanApplicationController {

    private final LoanApplicationService loanApplicationService;

    public LoanApplicationController(LoanApplicationService loanApplicationService) {
        this.loanApplicationService = loanApplicationService;
    }

    @PostMapping
    public ResponseEntity<LoanApplicationResponse> submit(
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            @Valid @RequestBody SubmitLoanApplicationRequest request) {
        var application = loanApplicationService.submit(request, idempotencyKey);
        return ResponseEntity
                .created(URI.create("/api/loan-applications/" + application.getId()))
                .body(LoanApplicationResponse.from(application));
    }

    @GetMapping
    public List<LoanApplicationResponse> list() {
        return loanApplicationService.list().stream()
                .map(LoanApplicationResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public LoanApplicationResponse get(@PathVariable Long id) {
        return LoanApplicationResponse.from(loanApplicationService.get(id));
    }

    @PostMapping("/{id}/verify")
    public LoanApplicationResponse verify(@PathVariable Long id, @Valid @RequestBody VerificationRequest request) {
        return LoanApplicationResponse.from(loanApplicationService.verify(id, request));
    }

    @PostMapping("/{id}/risk-assessment")
    public LoanApplicationResponse moveToRiskAssessment(@PathVariable Long id) {
        return LoanApplicationResponse.from(loanApplicationService.moveToRiskAssessment(id));
    }

    @PostMapping("/{id}/risk-assessment/decision")
    public LoanApplicationResponse assessRisk(@PathVariable Long id) {
        return LoanApplicationResponse.from(loanApplicationService.assessRisk(id));
    }

    @PostMapping("/{id}/manual-decision")
    public LoanApplicationResponse manualDecision(@PathVariable Long id, @Valid @RequestBody ManualDecisionRequest request) {
        return LoanApplicationResponse.from(loanApplicationService.manualDecision(id, request));
    }

    @GetMapping("/{id}/audit-logs")
    public List<AuditLogResponse> auditLogs(@PathVariable Long id) {
        return loanApplicationService.auditLogs(id).stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
