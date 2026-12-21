package com.claimflow.claimscore.claim;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaimRegistrationServiceTest {

    private static final LocalDate START_DATE = LocalDate.of(2026, 1, 1);
    private static final LocalDate END_DATE = LocalDate.of(2026, 12, 31);
    private static final PolicyCoverage COVERAGE = new PolicyCoverage("POL-1001", START_DATE, END_DATE);

    private final ClaimRegistrationService service = new ClaimRegistrationService();

    @Test
    void acceptsClaimWhenDateOfLossIsInsidePolicyPeriod() {
        ClaimRegistrationRequest request = new ClaimRegistrationRequest("POL-1001", LocalDate.of(2026, 6, 15));

        String result = service.registerClaim(COVERAGE, request);

        assertEquals("ACCEPTED", result);
    }

    @Test
    void acceptsClaimWhenDateOfLossEqualsStartDate() {
        ClaimRegistrationRequest request = new ClaimRegistrationRequest("POL-1001", START_DATE);

        String result = service.registerClaim(COVERAGE, request);

        assertEquals("ACCEPTED", result);
    }

    @Test
    void acceptsClaimWhenDateOfLossEqualsEndDate() {
        ClaimRegistrationRequest request = new ClaimRegistrationRequest("POL-1001", END_DATE);

        String result = service.registerClaim(COVERAGE, request);

        assertEquals("ACCEPTED", result);
    }

    @Test
    void refusesClaimWhenDateOfLossIsBeforeStartDate() {
        LocalDate beforeStart = START_DATE.minusDays(1);
        ClaimRegistrationRequest request = new ClaimRegistrationRequest("POL-1001", beforeStart);

        PolicyNotInForceException ex = assertThrows(
                PolicyNotInForceException.class,
                () -> service.registerClaim(COVERAGE, request)
        );

        assertTrue(ex.getMessage().contains("POL-1001"));
        assertTrue(ex.getMessage().contains(beforeStart.toString()));
    }

    @Test
    void refusesClaimWhenDateOfLossIsAfterEndDate() {
        LocalDate afterEnd = END_DATE.plusDays(1);
        ClaimRegistrationRequest request = new ClaimRegistrationRequest("POL-1001", afterEnd);

        PolicyNotInForceException ex = assertThrows(
                PolicyNotInForceException.class,
                () -> service.registerClaim(COVERAGE, request)
        );

        assertTrue(ex.getMessage().contains("POL-1001"));
        assertTrue(ex.getMessage().contains(afterEnd.toString()));
    }

    @Test
    void rejectsMismatchedPolicyNumbers() {
        PolicyCoverage coverage = new PolicyCoverage("POL-A", START_DATE, END_DATE);
        ClaimRegistrationRequest request = new ClaimRegistrationRequest("POL-B", LocalDate.of(2026, 6, 15));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.registerClaim(coverage, request)
        );

        assertTrue(ex.getMessage().contains("POL-A"));
        assertTrue(ex.getMessage().contains("POL-B"));
    }
}
