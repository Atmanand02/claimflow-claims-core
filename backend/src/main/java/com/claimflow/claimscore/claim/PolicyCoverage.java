package com.claimflow.claimscore.claim;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents the effective coverage period of a motor policy.
 */
public record PolicyCoverage(
        String policyNumber,
        LocalDate startDate,
        LocalDate endDate
) {
    public PolicyCoverage {
        Objects.requireNonNull(policyNumber, "policyNumber must not be null");
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(endDate, "endDate must not be null");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }
    }

    /**
     * BRD Section 11, Rule #6: A policy is in force from 00:00 on its start date
     * to 23:59 on its end date (both boundaries inclusive).
     */
    public boolean isInForceOn(LocalDate dateOfLoss) {
        Objects.requireNonNull(dateOfLoss, "dateOfLoss must not be null");
        return !dateOfLoss.isBefore(startDate) && !dateOfLoss.isAfter(endDate);
    }
}
