package com.claimflow.claimscore.stage;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "claim_stage_history")
public class ClaimStageHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long claimId;

    @Enumerated(EnumType.STRING)
    private ClaimStage fromStage;

    @Enumerated(EnumType.STRING)
    private ClaimStage toStage;

    private String actorId;
    private LocalDateTime movedAt;

    public ClaimStageHistory() {}

    public ClaimStageHistory(Long claimId, ClaimStage fromStage, ClaimStage toStage, String actorId) {
        this.claimId = claimId;
        this.fromStage = fromStage;
        this.toStage = toStage;
        this.actorId = actorId;
        this.movedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getClaimId() { return claimId; }
    public ClaimStage getFromStage() { return fromStage; }
    public ClaimStage getToStage() { return toStage; }
    public String getActorId() { return actorId; }
    public LocalDateTime getMovedAt() { return movedAt; }
}
