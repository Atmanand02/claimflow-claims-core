package com.claimflow.claimscore.claim;

import java.util.Objects;

/**
 * Validates policy coverage on the date of loss before allowing claim registration.
 */
public class ClaimRegistrationService {

    /**
     * Validates that the policy is in force on {@code request.dateOfLoss()}.
     *
     * @throws PolicyNotInForceException if the date of loss falls outside the policy period
     */
    public String registerClaim(PolicyCoverage coverage, ClaimRegistrationRequest request) {
        Objects.requireNonNull(coverage, "coverage must not be null");
        Objects.requireNonNull(request, "request must not be null");

        if (!coverage.policyNumber().equals(request.policyNumber())) {
            throw new IllegalArgumentException(
                    "Policy number mismatch: coverage is for " + coverage.policyNumber()
                            + " but request is for " + request.policyNumber()
            );
        }

        if (!coverage.isInForceOn(request.dateOfLoss())) {
            throw new PolicyNotInForceException(
                    coverage.policyNumber(),
                    request.dateOfLoss(),
                    coverage.startDate(),
                    coverage.endDate()
            );
        }

        return "ACCEPTED";
    }
}
