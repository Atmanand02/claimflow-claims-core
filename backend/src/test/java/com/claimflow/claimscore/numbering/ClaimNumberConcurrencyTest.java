
package com.claimflow.claimscore.numbering;

import com.claimflow.claimscore.numbering.service.ClaimNumberRegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@SpringBootTest
class ClaimNumberConcurrencyTest {

    private static final int TOTAL_REQUESTS = 20;

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("claimflow_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ClaimNumberRegistrationService registrationService;

    private UUID companyId;
    private UUID branchId;

    @BeforeEach
    void setUp() {
        String companyCode = "TEST-" + UUID.randomUUID();

        companyId = jdbcTemplate.queryForObject(
                """
                        INSERT INTO company (company_code)
                        VALUES (?)
                        RETURNING id
                        """,
                UUID.class,
                companyCode);

        branchId = jdbcTemplate.queryForObject(
                """
                        INSERT INTO branch (company_id, branch_code, branch_name)
                        VALUES (?, 'TST', 'Test Branch')
                        RETURNING id
                        """,
                UUID.class,
                companyId);
    }

    @Test
    void generatesTwentyUniqueConsecutiveNumbersForParallelRegistrations()
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(TOTAL_REQUESTS);

        CountDownLatch ready = new CountDownLatch(TOTAL_REQUESTS);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<String>> futures = new ArrayList<>();

            for (int i = 0; i < TOTAL_REQUESTS; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();

                    if (!start.await(15, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Timed out waiting for simultaneous start");
                    }

                    return registrationService.registerClaim(
                            companyId,
                            branchId,
                            LocalDate.of(2026, 12, 26));
                }));
            }

            assertTrue(
                    ready.await(15, TimeUnit.SECONDS),
                    "All registration threads should be ready");

            // Release all 20 requests together.
            start.countDown();

            List<String> actualNumbers = new ArrayList<>();

            for (Future<String> future : futures) {
                actualNumbers.add(future.get(60, TimeUnit.SECONDS));
            }

            // Verify all 20 numbers are unique.
            assertEquals(
                    TOTAL_REQUESTS,
                    actualNumbers.stream().distinct().count(),
                    "Duplicate claim numbers were generated");

            // Verify the exact consecutive sequence.
            List<String> expectedNumbers = IntStream
                    .rangeClosed(1, TOTAL_REQUESTS)
                    .mapToObj(sequence -> String.format(
                            "CLM/TST/2026-27/%06d",
                            sequence))
                    .toList();

            assertEquals(
                    expectedNumbers,
                    actualNumbers.stream().sorted().toList(),
                    "Claim numbers must be consecutive without gaps");

            // Verify all 20 claims were persisted.
            Integer claimCount = jdbcTemplate.queryForObject(
                    """
                            SELECT COUNT(*)
                            FROM claim
                            WHERE company_id = ? AND branch_id = ?
                            """,
                    Integer.class,
                    companyId,
                    branchId);

            assertEquals(TOTAL_REQUESTS, claimCount);

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void failedClaimRegistrationShouldNotIncrementExistingCounter() {

        LocalDate registrationDate = LocalDate.of(2026, 12, 26);

        // First successful registration consumes number 000001.
        String firstClaimNumber = registrationService.registerClaim(
                companyId,
                branchId,
                registrationDate);

        assertEquals("CLM/TST/2026-27/000001", firstClaimNumber);

        // Deliberately insert a conflicting claim for number 000002.
        String conflictingClaimNumber = "CLM/TST/2026-27/000002";

        jdbcTemplate.update(
                """
                        INSERT INTO claim (company_id, branch_id, claim_number)
                        VALUES (?, ?, ?)
                        """,
                companyId,
                branchId,
                conflictingClaimNumber);

        // Registration must fail because number 000002 already exists.
        assertThrows(
                DataIntegrityViolationException.class,
                () -> registrationService.registerClaim(
                        companyId,
                        branchId,
                        registrationDate));

        // The existing counter must remain at 1.
        Long lastSequence = jdbcTemplate.queryForObject(
                """
                        SELECT last_seq
                        FROM claim_number_sequence
                        WHERE company_id = ?
                          AND branch_id = ?
                          AND financial_year = '2026-27'
                        """,
                Long.class,
                companyId,
                branchId);

        assertEquals(
                1L,
                lastSequence,
                "Failed registration must not increment the existing counter");

        // Remove the deliberately inserted conflicting claim.
        jdbcTemplate.update(
                """
                        DELETE FROM claim
                        WHERE company_id = ?
                          AND branch_id = ?
                          AND claim_number = ?
                        """,
                companyId,
                branchId,
                conflictingClaimNumber);

        // The next registration must receive 000002.
        String nextClaimNumber = registrationService.registerClaim(
                companyId,
                branchId,
                registrationDate);

        assertEquals(
                conflictingClaimNumber,
                nextClaimNumber);
    }

    @Test
    void shouldResetNumberingWhenFinancialYearChanges() {

        String marchClaim = registrationService.registerClaim(
                companyId,
                branchId,
                LocalDate.of(2027, 3, 31));

        String aprilClaim = registrationService.registerClaim(
                companyId,
                branchId,
                LocalDate.of(2027, 4, 1));

        assertEquals(
                "CLM/TST/2026-27/000001",
                marchClaim);

        assertEquals(
                "CLM/TST/2027-28/000001",
                aprilClaim);
    }
}
