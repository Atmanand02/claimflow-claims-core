package com.claimflow.claimscore.claim.stage;

import com.claimflow.claimscore.claim.stage.service.impl.ClaimStageServiceImpl;
import com.claimflow.claimscore.claim.stage.service.StagePrerequisites;
import com.claimflow.claimscore.claim.stage.service.impl.PendingDocumentPrerequisites;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.claimflow.claimscore.claim.stage.ClaimStage.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ClaimStageServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final StagePrerequisites prerequisites = mock(StagePrerequisites.class);
    private final ClaimStageServiceImpl service = new ClaimStageServiceImpl(jdbc, prerequisites);

    @Test
    void rejectsMissingClaim() {
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(1L), eq(2L)))
                .thenReturn(List.of());
        var error = assertThrows(ResponseStatusException.class,
                () -> service.transition(1, 2, 3, REGISTERED, SURVEY_ASSIGNED, null));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void rejectsStaleOrSkippedStage() {
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(1L), eq(2L)))
                .thenReturn(List.of("REGISTERED"));
        var stale = assertThrows(ResponseStatusException.class,
                () -> service.transition(1, 2, 3, INSPECTED, ASSESSED, null));
        var skipped = assertThrows(ResponseStatusException.class,
                () -> service.transition(1, 2, 3, REGISTERED, SETTLED, null));
        assertEquals(HttpStatus.CONFLICT, stale.getStatusCode());
        assertEquals(HttpStatus.CONFLICT, skipped.getStatusCode());
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void recordsSuccessfulChangeAndActor() {
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), eq(1L), eq(2L)))
                .thenReturn(List.of("REGISTERED"));
        var result = service.transition(1, 2, 3, REGISTERED, SURVEY_ASSIGNED, "Assigned");
        assertEquals(SURVEY_ASSIGNED, result.toStage());
        verify(prerequisites).verify(1, 2, REGISTERED, SURVEY_ASSIGNED);
        verify(jdbc).update(contains("UPDATE claim SET"), eq("SURVEY_ASSIGNED"), eq(1L), eq(2L));
        verify(jdbc).update(contains("INSERT INTO claim_stage_history"), eq(1L), eq(2L),
                eq("REGISTERED"), eq("SURVEY_ASSIGNED"), eq(3L), any(java.sql.Timestamp.class), eq("Assigned"));
    }

    @Test
    void progressionPastAssessmentWaitsForDocumentChecks() {
        var gate = new PendingDocumentPrerequisites();
        assertThrows(ResponseStatusException.class, () -> gate.verify(1, 2, ASSESSED, APPROVED));
        assertDoesNotThrow(() -> gate.verify(1, 2, REGISTERED, SURVEY_ASSIGNED));
    }
}
