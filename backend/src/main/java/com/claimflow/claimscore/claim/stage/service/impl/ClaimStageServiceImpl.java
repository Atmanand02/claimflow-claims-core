package com.claimflow.claimscore.claim.stage.service.impl;

import com.claimflow.claimscore.claim.stage.ClaimStage;
import com.claimflow.claimscore.claim.stage.ClaimStageRules;
import com.claimflow.claimscore.claim.stage.service.ClaimStageService;
import com.claimflow.claimscore.claim.stage.service.StagePrerequisites;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Service
public class ClaimStageServiceImpl implements ClaimStageService {
    private final JdbcTemplate jdbc;
    private final StagePrerequisites prerequisites;

    public ClaimStageServiceImpl(JdbcTemplate jdbc, StagePrerequisites prerequisites) {
        this.jdbc = jdbc;
        this.prerequisites = prerequisites;
    }

    @Override
    @Transactional
    public StageChange transition(long companyId, long claimId, long actorUserId,
                                  ClaimStage expectedStage, ClaimStage nextStage, String reason) {
        if (expectedStage == null || nextStage == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Both stages are required");
        }
        List<String> rows = jdbc.query("""
                SELECT current_stage FROM claim
                WHERE company_id = ? AND claim_id = ? FOR UPDATE
                """, (rs, rowNum) -> rs.getString("current_stage"), companyId, claimId);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found");
        }
        ClaimStage current = ClaimStage.valueOf(rows.getFirst());
        if (current != expectedStage || !ClaimStageRules.allows(current, nextStage)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Claim stage transition is not allowed");
        }
        prerequisites.verify(companyId, claimId, current, nextStage);
        Instant changedAt = Instant.now();
        jdbc.update("UPDATE claim SET current_stage = ? WHERE company_id = ? AND claim_id = ?",
                nextStage.name(), companyId, claimId);
        jdbc.update("""
                INSERT INTO claim_stage_history
                  (company_id, claim_id, from_stage, to_stage, changed_by, changed_at, reason)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, companyId, claimId, current.name(), nextStage.name(), actorUserId,
                Timestamp.from(changedAt), reason);
        return new StageChange(claimId, current, nextStage, changedAt);
    }
}
