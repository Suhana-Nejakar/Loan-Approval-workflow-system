package com.stackly.loanapproval.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SubmitLoanApplicationRequest(
        @NotBlank @Size(max = 120) String applicantName,
        @NotBlank @Email @Size(max = 160) String applicantEmail,
        @NotNull @DecimalMin(value = "1000.00") BigDecimal requestedAmount,
        @NotNull @DecimalMin(value = "1.00") BigDecimal annualIncome,
        @NotNull @Min(300) @Max(850) Integer creditScore,
        @NotNull @Min(0) Integer existingDebt
) {
}
