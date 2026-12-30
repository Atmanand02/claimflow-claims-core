package com.claimflow.claimscore.document;

import java.util.List;

public enum ClaimType {
    ACCIDENT(List.of("RC_BOOK", "DRIVING_LICENSE", "DAMAGE_PHOTO", "REPAIR_BILL")),
    THEFT(List.of("RC_BOOK", "FIR_COPY", "POLICY_COPY", "ID_PROOF")),
    WINDSHIELD_GLASS(List.of("RC_BOOK", "DAMAGE_PHOTO", "REPAIR_BILL"));

    private final List<String> requiredDocuments;

    ClaimType(List<String> requiredDocuments) {
        this.requiredDocuments = requiredDocuments;
    }

    public List<String> getRequiredDocuments() {
        return requiredDocuments;
    }
}
