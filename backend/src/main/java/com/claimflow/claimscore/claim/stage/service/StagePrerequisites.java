package com.claimflow.claimscore.claim.stage.service;

import com.claimflow.claimscore.claim.stage.ClaimStage;

public interface StagePrerequisites {
    void verify(long companyId, long claimId, ClaimStage from, ClaimStage to);
}
