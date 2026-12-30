package com.claimflow.claimscore.stage;

import java.util.Map;
import java.util.Set;

public enum ClaimStage {
    REGISTERED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    CLOSED;

    private static final Map<ClaimStage, Set<ClaimStage>> ALLOWED_TRANSITIONS = Map.of(
            REGISTERED, Set.of(UNDER_REVIEW),
            UNDER_REVIEW, Set.of(APPROVED, REJECTED),
            APPROVED, Set.of(CLOSED),
            REJECTED, Set.of(CLOSED),
            CLOSED, Set.of()
    );

    public boolean canTransitionTo(ClaimStage nextStage) {
        return ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(nextStage);
    }
}
