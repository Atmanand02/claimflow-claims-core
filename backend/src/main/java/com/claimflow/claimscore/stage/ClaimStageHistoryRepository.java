package com.claimflow.claimscore.stage;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClaimStageHistoryRepository extends JpaRepository<ClaimStageHistory, Long> {
    List<ClaimStageHistory> findByClaimIdOrderByMovedAtAsc(Long claimId);
}
