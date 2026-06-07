package com.stackly.loanapproval.service;

import com.stackly.loanapproval.dto.SubmitLoanApplicationRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

@Service
public class RequestHashService {

    public String hash(SubmitLoanApplicationRequest request) {
        String canonical = String.join("|",
                request.applicantName().trim(),
                request.applicantEmail().trim().toLowerCase(),
                request.requestedAmount().stripTrailingZeros().toPlainString(),
                request.annualIncome().stripTrailingZeros().toPlainString(),
                request.creditScore().toString(),
                request.existingDebt().toString());
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
