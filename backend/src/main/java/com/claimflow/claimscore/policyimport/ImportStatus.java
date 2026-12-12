package com.claimflow.claimscore.policyimport;

/**
 * Outcome status for each input row processed by the policy CSV loader.
 */
public enum ImportStatus {
    LOADED,
    CORRECTED,
    LEFT_OUT
}
