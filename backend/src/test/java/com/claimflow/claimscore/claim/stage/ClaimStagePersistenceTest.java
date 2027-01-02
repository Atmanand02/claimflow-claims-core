package com.claimflow.claimscore.claim.stage;

import com.claimflow.claimscore.claim.stage.service.ClaimStageService;
import com.claimflow.claimscore.claim.stage.service.impl.ClaimStageServiceImpl;
import com.claimflow.claimscore.claim.stage.service.impl.PendingDocumentPrerequisites;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static com.claimflow.claimscore.claim.stage.ClaimStage.*;
import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ClaimStageServiceImpl.class, PendingDocumentPrerequisites.class})
@Testcontainers(disabledWithoutDocker = true)
class ClaimStagePersistenceTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired ClaimStageService stages;

    @Test
    void persistsChangeAndHistoryAndRejectsStaleUpdate() {
        Long company = jdbc.queryForObject("""
                INSERT INTO organisation (company_code, company_name)
                VALUES ('STAGE_TEST', 'Test Company') RETURNING company_id
                """, Long.class);
        Long branch = jdbc.queryForObject("""
                INSERT INTO branch (company_id, branch_code, branch_name)
                VALUES (?, 'B1', 'Test Branch') RETURNING branch_id
                """, Long.class, company);
        Long role = jdbc.queryForObject("""
                INSERT INTO app_role (company_id, role_code, role_name)
                VALUES (?, 'TEST', 'Test Role') RETURNING role_id
                """, Long.class, company);
        Long actor = jdbc.queryForObject("""
                INSERT INTO app_user (company_id, role_id, login_name, display_name, password_hash)
                VALUES (?, ?, 'test-actor', 'Test Actor', 'test-fixture') RETURNING user_id
                """, Long.class, company, role);
        Long claim = jdbc.queryForObject("""
                INSERT INTO claim (company_id, branch_id, claim_number, financial_year_start_year,
                  sequence_number, policy_number, vehicle_registration_number, date_of_loss, created_by)
                VALUES (?, ?, 'TEST-1', 2026, 1, 'TEST-POLICY', 'TEST-VEHICLE', DATE '2026-01-01', ?)
                RETURNING claim_id
                """, Long.class, company, branch, actor);

        stages.transition(company, claim, actor, REGISTERED, SURVEY_ASSIGNED, "Assigned");
        assertEquals("SURVEY_ASSIGNED", jdbc.queryForObject(
                "SELECT current_stage FROM claim WHERE company_id = ? AND claim_id = ?", String.class, company, claim));
        assertEquals(actor, jdbc.queryForObject("""
                SELECT changed_by FROM claim_stage_history WHERE company_id = ? AND claim_id = ?
                  AND from_stage = 'REGISTERED' AND to_stage = 'SURVEY_ASSIGNED'
                """, Long.class, company, claim));
        assertThrows(ResponseStatusException.class,
                () -> stages.transition(company, claim, actor, REGISTERED, SURVEY_ASSIGNED, null));
        assertEquals(1, jdbc.queryForObject("""
                SELECT count(*) FROM claim_stage_history WHERE company_id = ? AND claim_id = ?
                """, Integer.class, company, claim));
    }
}
