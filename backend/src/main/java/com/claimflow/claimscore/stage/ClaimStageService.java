package com.claimflow.claimscore.stage;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ClaimStageService {

    private final ClaimStageHistoryRepository historyRepository;

    public ClaimStageService(ClaimStageHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    public ClaimStageHistory moveStage(Long claimId, ClaimStage currentStage, ClaimStage nextStage, String actorId) {
        if (!currentStage.canTransitionTo(nextStage)) {
            throw new IllegalStateException("Disallowed stage move from " + currentStage + " to " + nextStage);
        }
        ClaimStageHistory history = new ClaimStageHistory(claimId, currentStage, nextStage, actorId);
        return historyRepository.save(history);
    }

    public List<ClaimStageHistory> getHistory(Long claimId) {
        return historyRepository.findByClaimIdOrderByMovedAtAsc(claimId);
    }
}
