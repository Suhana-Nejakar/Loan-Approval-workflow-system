package com.stackly.loanapproval.service;

import com.stackly.loanapproval.dto.ManualDecisionRequest;
import com.stackly.loanapproval.dto.SubmitLoanApplicationRequest;
import com.stackly.loanapproval.dto.VerificationRequest;
import com.stackly.loanapproval.exception.IdempotencyConflictException;
import com.stackly.loanapproval.exception.InvalidWorkflowTransitionException;
import com.stackly.loanapproval.exception.ResourceNotFoundException;
import com.stackly.loanapproval.model.Approval;
import com.stackly.loanapproval.model.DecisionOutcome;
import com.stackly.loanapproval.model.IdempotencyRecord;
import com.stackly.loanapproval.model.LoanApplication;
import com.stackly.loanapproval.model.LoanStatus;
import com.stackly.loanapproval.model.Verification;
import com.stackly.loanapproval.model.VerificationStatus;
import com.stackly.loanapproval.repository.ApprovalRepository;
import com.stackly.loanapproval.repository.AuditLogRepository;
import com.stackly.loanapproval.repository.IdempotencyRecordRepository;
import com.stackly.loanapproval.repository.LoanApplicationRepository;
import com.stackly.loanapproval.repository.VerificationRepository;
import com.stackly.loanapproval.workflow.LoanWorkflowStateMachine;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanApplicationService {

    private static final String SYSTEM_ACTOR = "system";

    private final LoanApplicationRepository loanApplicationRepository;
    private final VerificationRepository verificationRepository;
    private final ApprovalRepository approvalRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final AuditLogRepository auditLogRepository;
    private final RequestHashService requestHashService;
    private final RiskAssessmentService riskAssessmentService;
    private final LoanWorkflowStateMachine stateMachine;
    private final AuditService auditService;

    public LoanApplicationService(
            LoanApplicationRepository loanApplicationRepository,
            VerificationRepository verificationRepository,
            ApprovalRepository approvalRepository,
            IdempotencyRecordRepository idempotencyRecordRepository,
            AuditLogRepository auditLogRepository,
            RequestHashService requestHashService,
            RiskAssessmentService riskAssessmentService,
            LoanWorkflowStateMachine stateMachine,
            AuditService auditService) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.verificationRepository = verificationRepository;
        this.approvalRepository = approvalRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.auditLogRepository = auditLogRepository;
        this.requestHashService = requestHashService;
        this.riskAssessmentService = riskAssessmentService;
        this.stateMachine = stateMachine;
        this.auditService = auditService;
    }

    @Transactional
    public LoanApplication submit(SubmitLoanApplicationRequest request, String idempotencyKey) {
        String requestHash = requestHashService.hash(request);

        return idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey)
                .map(record -> existingSubmission(record, requestHash))
                .orElseGet(() -> createSubmission(request, idempotencyKey, requestHash));
    }

    @Transactional(readOnly = true)
    public LoanApplication get(Long id) {
        return loanApplicationRepository.findWithVerificationAndApprovalById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<LoanApplication> list() {
        return loanApplicationRepository.findAll();
    }

    @Transactional
    public LoanApplication verify(Long id, VerificationRequest request) {
        LoanApplication application = lockedApplication(id);
        if (application.getStatus() != LoanStatus.SUBMITTED) {
            throw new InvalidWorkflowTransitionException("Only SUBMITTED applications can be verified");
        }

        boolean passed = request.identityVerified() && request.incomeVerified();
        LoanStatus nextStatus = passed ? LoanStatus.VERIFIED : LoanStatus.REJECTED;
        Verification verification = new Verification();
        verification.setLoanApplication(application);
        verification.setIdentityVerified(request.identityVerified());
        verification.setIncomeVerified(request.incomeVerified());
        verification.setStatus(passed ? VerificationStatus.PASSED : VerificationStatus.FAILED);
        verification.setNotes(request.notes());
        verificationRepository.save(verification);

        application.setVerification(verification);
        transition(application, nextStatus, passed ? "Verification passed" : "Verification failed", "verifier");
        return application;
    }

    @Transactional
    public LoanApplication moveToRiskAssessment(Long id) {
        LoanApplication application = lockedApplication(id);
        transition(application, LoanStatus.RISK_ASSESSMENT, "Application moved to risk assessment", SYSTEM_ACTOR);
        return application;
    }

    @Transactional
    public LoanApplication assessRisk(Long id) {
        LoanApplication application = lockedApplication(id);
        if (application.getStatus() != LoanStatus.RISK_ASSESSMENT) {
            throw new InvalidWorkflowTransitionException("Risk assessment requires RISK_ASSESSMENT status");
        }

        RiskDecision decision = riskAssessmentService.assess(application);
        application.setRiskLevel(decision.riskLevel());
        application.setDecisionReason(decision.reason());

        LoanStatus nextStatus = switch (decision.outcome()) {
            case APPROVED -> LoanStatus.APPROVED;
            case REJECTED -> LoanStatus.REJECTED;
            case MANUAL_REVIEW -> LoanStatus.MANUAL_REVIEW;
        };
        transition(application, nextStatus, decision.reason(), "risk-engine");

        if (decision.outcome() != DecisionOutcome.MANUAL_REVIEW) {
            saveApproval(application, decision.outcome(), decision.reason());
        }
        return application;
    }

    @Transactional
    public LoanApplication manualDecision(Long id, ManualDecisionRequest request) {
        if (request.outcome() == DecisionOutcome.MANUAL_REVIEW) {
            throw new InvalidWorkflowTransitionException("Manual decision must be APPROVED or REJECTED");
        }

        LoanApplication application = lockedApplication(id);
        if (application.getStatus() != LoanStatus.MANUAL_REVIEW) {
            throw new InvalidWorkflowTransitionException("Manual decision requires MANUAL_REVIEW status");
        }

        LoanStatus nextStatus = request.outcome() == DecisionOutcome.APPROVED
                ? LoanStatus.APPROVED
                : LoanStatus.REJECTED;
        String reason = request.reason() == null || request.reason().isBlank()
                ? "Manual decision: " + request.outcome()
                : request.reason();
        application.setDecisionReason(reason);
        transition(application, nextStatus, reason, "loan-officer");
        saveApproval(application, request.outcome(), reason);
        return application;
    }

    @Transactional(readOnly = true)
    public List<com.stackly.loanapproval.model.AuditLog> auditLogs(Long id) {
        if (!loanApplicationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Loan application not found: " + id);
        }
        return auditLogRepository.findByLoanApplicationIdOrderByCreatedAtAsc(id);
    }

    private LoanApplication existingSubmission(IdempotencyRecord record, String requestHash) {
        if (!record.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException("Idempotency-Key was reused with a different payload");
        }
        return get(record.getLoanApplicationId());
    }

    private LoanApplication createSubmission(SubmitLoanApplicationRequest request, String idempotencyKey, String requestHash) {
        idempotencyRecordRepository.findByRequestHash(requestHash).ifPresent(record -> {
            throw new IdempotencyConflictException("Duplicate loan submission detected");
        });

        LoanApplication application = new LoanApplication();
        application.setApplicantName(request.applicantName().trim());
        application.setApplicantEmail(request.applicantEmail().trim().toLowerCase());
        application.setRequestedAmount(request.requestedAmount());
        application.setAnnualIncome(request.annualIncome());
        application.setCreditScore(request.creditScore());
        application.setExistingDebt(request.existingDebt());
        LoanApplication saved = loanApplicationRepository.save(application);

        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(idempotencyKey);
        record.setRequestHash(requestHash);
        record.setLoanApplicationId(saved.getId());
        try {
            idempotencyRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            throw new IdempotencyConflictException("Duplicate or conflicting idempotency request");
        }
        auditService.record(saved.getId(), null, LoanStatus.SUBMITTED, "Loan application submitted", "applicant");
        return saved;
    }

    private LoanApplication lockedApplication(Long id) {
        return loanApplicationRepository.findLockedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found: " + id));
    }

    private void transition(LoanApplication application, LoanStatus to, String message, String actor) {
        LoanStatus from = application.getStatus();
        stateMachine.validateTransition(from, to);
        application.setStatus(to);
        application.touch();
        auditService.record(application.getId(), from, to, message, actor);
    }

    private void saveApproval(LoanApplication application, DecisionOutcome outcome, String reason) {
        Approval approval = new Approval();
        approval.setLoanApplication(application);
        approval.setOutcome(outcome);
        approval.setReason(reason);
        approvalRepository.save(approval);
        application.setApproval(approval);
    }
}
