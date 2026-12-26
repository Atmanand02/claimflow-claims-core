package com.claimflow.claimscore.numbering.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ClaimNumberRegistrationService {

    private final JdbcTemplate jdbcTemplate;

    public ClaimNumberRegistrationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Creates a claim record and allocates its number atomically.
     *
     * Number format: CLM/BRANCH_CODE/YYYY-YY/000001
     *
     * @return generated claim number
     */
    @Transactional
    public String registerClaim(
            UUID companyId,
            UUID branchId,
            LocalDate registrationDate) {
        if (companyId == null || branchId == null || registrationDate == null) {
            throw new IllegalArgumentException(
                    "Company, branch and registration date are required");
        }

        // 1. Verify that the branch belongs to the company and is active.
        List<BranchInfo> branches = jdbcTemplate.query(
                """
                        SELECT branch_code, is_active
                        FROM branch
                        WHERE company_id = ? AND id = ?
                        """,
                (rs, rowNum) -> new BranchInfo(
                        rs.getString("branch_code"),
                        rs.getBoolean("is_active")),
                companyId,
                branchId);

        if (branches.isEmpty()) {
            throw new IllegalArgumentException(
                    "Branch does not exist for the specified company");
        }

        BranchInfo branch = branches.get(0);

        if (!branch.active()) {
            throw new IllegalArgumentException("Branch is inactive");
        }

        // 2. Calculate the financial year using the registration date.
        String financialYear = calculateFinancialYear(registrationDate);

        // 3. Create the counter row if it does not already exist.
        jdbcTemplate.update(
                """
                        INSERT INTO claim_number_sequence
                            (company_id, branch_id, financial_year, last_seq)
                        VALUES (?, ?, ?, 0)
                        ON CONFLICT (company_id, branch_id, financial_year)
                        DO NOTHING
                        """,
                companyId,
                branchId,
                financialYear);

        // 4. Lock the counter row. Concurrent transactions must wait here.
        Long lastSequence = jdbcTemplate.queryForObject(
                """
                        SELECT last_seq
                        FROM claim_number_sequence
                        WHERE company_id = ?
                          AND branch_id = ?
                          AND financial_year = ?
                        FOR UPDATE
                        """,
                Long.class,
                companyId,
                branchId,
                financialYear);

        if (lastSequence == null || lastSequence >= 999999) {
            throw new IllegalStateException(
                    "Claim number limit reached for this branch and financial year");
        }

        // 5. Increment the counter.
        long nextSequence = lastSequence + 1;

        jdbcTemplate.update(
                """
                        UPDATE claim_number_sequence
                        SET last_seq = ?
                        WHERE company_id = ?
                          AND branch_id = ?
                          AND financial_year = ?
                        """,
                nextSequence,
                companyId,
                branchId,
                financialYear);

        // 6. Generate the formatted claim number.
        String claimNumber = String.format(
                Locale.ROOT,
                "CLM/%s/%s/%06d",
                branch.branchCode(),
                financialYear,
                nextSequence);

        // 7. Insert the claim in the SAME transaction.
        jdbcTemplate.update(
                """
                        INSERT INTO claim (company_id, branch_id, claim_number)
                        VALUES (?, ?, ?)
                        """,
                companyId,
                branchId,
                claimNumber);

        return claimNumber;
    }

    private String calculateFinancialYear(LocalDate date) {
        int year = date.getYear();

        if (date.getMonthValue() >= 4) {
            return String.format(
                    Locale.ROOT, "%d-%02d", year, (year + 1) % 100);
        }

        return String.format(
                Locale.ROOT, "%d-%02d", year - 1, year % 100);
    }

    private record BranchInfo(String branchCode, boolean active) {
    }
}