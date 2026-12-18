package com.claimflow.claimscore.policyimport;

/**
 * Row-level outcome for a single data row in the policy CSV.
 */
public record PolicyRowResult(
        int rowNumber,
        String policyNumber,
        ImportStatus status,
        String correctionDetails,
        String leftOutReason
) {
}
