package com.stackly.loanapproval.dto;

import com.stackly.loanapproval.model.DecisionOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ManualDecisionRequest(
        @NotNull DecisionOutcome outcome,
        @Size(max = 500) String reason
) {
}
