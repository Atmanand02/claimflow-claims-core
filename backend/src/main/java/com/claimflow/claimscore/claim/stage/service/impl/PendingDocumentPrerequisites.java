package com.claimflow.claimscore.claim.stage.service.impl;

import com.claimflow.claimscore.claim.stage.ClaimStage;
import com.claimflow.claimscore.claim.stage.service.StagePrerequisites;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PendingDocumentPrerequisites implements StagePrerequisites {
    @Override
    public void verify(long companyId, long claimId, ClaimStage from, ClaimStage to) {
        if (from == ClaimStage.ASSESSED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Required-document checks must be integrated before progressing beyond assessment");
        }
    }
}
