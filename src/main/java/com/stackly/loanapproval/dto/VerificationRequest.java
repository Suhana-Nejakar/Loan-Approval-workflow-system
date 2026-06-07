package com.stackly.loanapproval.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerificationRequest(
        @NotNull Boolean identityVerified,
        @NotNull Boolean incomeVerified,
        @Size(max = 500) String notes
) {
}
