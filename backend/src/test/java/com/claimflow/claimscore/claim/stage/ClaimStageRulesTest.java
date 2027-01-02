package com.claimflow.claimscore.claim.stage;

import org.junit.jupiter.api.Test;

import static com.claimflow.claimscore.claim.stage.ClaimStage.*;
import static org.junit.jupiter.api.Assertions.*;

class ClaimStageRulesTest {
    @Test
    void allowsPrimaryLifecycleAndRejection() {
        assertTrue(ClaimStageRules.allows(REGISTERED, SURVEY_ASSIGNED));
        assertTrue(ClaimStageRules.allows(SURVEY_ASSIGNED, INSPECTED));
        assertTrue(ClaimStageRules.allows(INSPECTED, ASSESSED));
        assertTrue(ClaimStageRules.allows(ASSESSED, APPROVED));
        assertTrue(ClaimStageRules.allows(ASSESSED, REJECTED));
        assertTrue(ClaimStageRules.allows(APPROVED, REPAIRED));
        assertTrue(ClaimStageRules.allows(REPAIRED, SETTLED));
        assertTrue(ClaimStageRules.allows(SETTLED, CLOSED));
    }

    @Test
    void rejectsSkippedRepeatedAndUnresolvedTransitions() {
        assertFalse(ClaimStageRules.allows(REGISTERED, SETTLED));
        assertFalse(ClaimStageRules.allows(INSPECTED, INSPECTED));
        assertFalse(ClaimStageRules.allows(REJECTED, CLOSED));
        assertFalse(ClaimStageRules.allows(CLOSED, REGISTERED));
        assertFalse(ClaimStageRules.allows(REGISTERED, CANCELLED));
        assertFalse(ClaimStageRules.allows(null, REGISTERED));
        assertFalse(ClaimStageRules.allows(REGISTERED, null));
    }
}
