package com.stackly.loanapproval.service;

import com.stackly.loanapproval.model.DecisionOutcome;
import com.stackly.loanapproval.model.RiskLevel;

public record RiskDecision(RiskLevel riskLevel, DecisionOutcome outcome, String reason) {
}
