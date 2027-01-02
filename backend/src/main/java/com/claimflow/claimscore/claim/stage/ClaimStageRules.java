package com.claimflow.claimscore.claim.stage;

import java.util.Map;
import java.util.Set;

import static com.claimflow.claimscore.claim.stage.ClaimStage.*;

public final class ClaimStageRules {
    private static final Map<ClaimStage, Set<ClaimStage>> NEXT = Map.of(
            REGISTERED, Set.of(SURVEY_ASSIGNED),
            SURVEY_ASSIGNED, Set.of(INSPECTED),
            INSPECTED, Set.of(ASSESSED),
            ASSESSED, Set.of(APPROVED, REJECTED),
            APPROVED, Set.of(REPAIRED),
            REPAIRED, Set.of(SETTLED),
            SETTLED, Set.of(CLOSED));

    private ClaimStageRules() {}

    public static boolean allows(ClaimStage from, ClaimStage to) {
        return from != null && to != null && NEXT.getOrDefault(from, Set.of()).contains(to);
    }
}
