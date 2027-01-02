package com.claimflow.claimscore.claim.stage.service;

import com.claimflow.claimscore.claim.stage.ClaimStage;

import java.time.Instant;

public interface ClaimStageService {
    StageChange transition(long companyId, long claimId, long actorUserId,
                           ClaimStage expectedStage, ClaimStage nextStage, String reason);

    record StageChange(long claimId, ClaimStage fromStage, ClaimStage toStage, Instant changedAt) {}
}
