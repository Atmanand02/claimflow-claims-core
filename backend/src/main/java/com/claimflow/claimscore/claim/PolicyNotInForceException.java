package com.claimflow.claimscore.claim;

import java.time.LocalDate;

/**
 * Thrown when a claim registration is refused because the policy is not in force
 * on the date of loss (BRD Section 7.3, Requirement R8).
 */
public class PolicyNotInForceException extends RuntimeException {

    public PolicyNotInForceException(String policyNumber, LocalDate dateOfLoss, LocalDate startDate, LocalDate endDate) {
        super(String.format(
                "Policy %s is not in force on date of loss %s (coverage period: %s to %s)",
                policyNumber, dateOfLoss, startDate, endDate
        ));
    }
}
