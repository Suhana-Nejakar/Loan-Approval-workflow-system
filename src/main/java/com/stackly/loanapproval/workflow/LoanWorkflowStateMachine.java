package com.stackly.loanapproval.workflow;

import com.stackly.loanapproval.exception.InvalidWorkflowTransitionException;
import com.stackly.loanapproval.model.LoanStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class LoanWorkflowStateMachine {

    private final Map<LoanStatus, Set<LoanStatus>> transitions = new EnumMap<>(LoanStatus.class);

    public LoanWorkflowStateMachine() {
        transitions.put(LoanStatus.SUBMITTED, EnumSet.of(LoanStatus.VERIFIED, LoanStatus.REJECTED));
        transitions.put(LoanStatus.VERIFIED, EnumSet.of(LoanStatus.RISK_ASSESSMENT));
        transitions.put(LoanStatus.RISK_ASSESSMENT, EnumSet.of(LoanStatus.APPROVED, LoanStatus.REJECTED, LoanStatus.MANUAL_REVIEW));
        transitions.put(LoanStatus.MANUAL_REVIEW, EnumSet.of(LoanStatus.APPROVED, LoanStatus.REJECTED));
        transitions.put(LoanStatus.APPROVED, EnumSet.noneOf(LoanStatus.class));
        transitions.put(LoanStatus.REJECTED, EnumSet.noneOf(LoanStatus.class));
    }

    public void validateTransition(LoanStatus from, LoanStatus to) {
        if (!transitions.getOrDefault(from, Set.of()).contains(to)) {
            throw new InvalidWorkflowTransitionException("Invalid transition from " + from + " to " + to);
        }
    }
}
