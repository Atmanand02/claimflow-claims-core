package com.claimflow.claimscore.policyimport;

/**
 * Aggregate counts for a policy CSV import run.
 */
public record PolicyImportSummary(
        int totalInputRows,
        int loadedCount,
        int correctedCount,
        int leftOutCount,
        int totalAcceptedCount
) {
    public boolean isBalanced() {
        return totalInputRows == loadedCount + correctedCount + leftOutCount
                && totalAcceptedCount == loadedCount + correctedCount;
    }
}
