package com.claimflow.claimscore.policyimport;

import java.util.List;

/**
 * Complete result of a read-only policy CSV load, including summary and row-level outcomes.
 */
public record PolicyImportReport(
        PolicyImportSummary summary,
        List<PolicyRowResult> rows
) {
}
