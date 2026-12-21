package com.claimflow.claimscore.claim;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Minimal request for validating and registering a motor own-damage claim.
 */
public record ClaimRegistrationRequest(
        String policyNumber,
        LocalDate dateOfLoss
) {
    public ClaimRegistrationRequest {
        Objects.requireNonNull(policyNumber, "policyNumber must not be null");
        Objects.requireNonNull(dateOfLoss, "dateOfLoss must not be null");
    }
}
