package com.claimflow.claimscore.policyimport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolicyCsvLoaderTest {

    private static final String HEADER =
            "POL_NO,INSURED,MOBILE,REG_NO,MAKE_MODEL,MFG_YR,IDV,COVER,START_DT,END_DT,BRANCH,NCB,ADDON";

    private final PolicyCsvLoader loader = new PolicyCsvLoader();

    @TempDir
    Path tempDir;

    @Test
    void loadsValidRecordsUnchanged() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                "POL-1001,Aarav Sharma,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,2026-01-01,2026-12-31,Pune,20,ZERO_DEP"
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(1, report.summary().totalInputRows());
        assertEquals(1, report.summary().loadedCount());
        assertEquals(0, report.summary().correctedCount());
        assertEquals(0, report.summary().leftOutCount());
        assertEquals(1, report.summary().totalAcceptedCount());
        assertTrue(report.summary().isBalanced());

        PolicyRowResult row = report.rows().get(0);
        assertEquals(1, row.rowNumber());
        assertEquals("POL-1001", row.policyNumber());
        assertEquals(ImportStatus.LOADED, row.status());
    }

    @Test
    void correctsSafeFormattingIssues() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                " POL-1002 ,Priya Nair,98765 43210,mh12 ab 9999,Hyundai i20,2022,550000,OD,01/02/2026,31/01/2027,Pune,25%,",
                "POL-1003,Rohan Kulkarni,,MH14CD5678,Honda Activa,2020,,OD,2026-03-01,2027-02-28,Mumbai,0,"
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(2, report.summary().totalInputRows());
        assertEquals(1, report.summary().loadedCount());
        assertEquals(1, report.summary().correctedCount());
        assertEquals(0, report.summary().leftOutCount());
        assertEquals(2, report.summary().totalAcceptedCount());
        assertTrue(report.summary().isBalanced());

        PolicyRowResult corrected = report.rows().get(0);
        assertEquals(1, corrected.rowNumber());
        assertEquals("POL-1002", corrected.policyNumber());
        assertEquals(ImportStatus.CORRECTED, corrected.status());
        assertTrue(corrected.correctionDetails().contains("POL_NO"));
        assertTrue(corrected.correctionDetails().contains("MOBILE"));
        assertTrue(corrected.correctionDetails().contains("REG_NO"));
        assertTrue(corrected.correctionDetails().contains("NCB"));
    }

    @Test
    void leavesOutInvalidAndMissingRequiredRecords() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                "POL-2001,,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-2002,Test User,9876543210,MH12AB1234,Maruti Swift,INVALID_YR,450000,OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-2003,Test User,9876543210,MH12AB1234,Maruti Swift,2021,-100,OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-2004,Test User,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,2026-12-31,2026-01-01,Pune,20,",
                "POL-2005,Test User,123,MH12AB1234,Maruti Swift,2021,450000,OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-2006,TooFewColumns"
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(6, report.summary().totalInputRows());
        assertEquals(0, report.summary().loadedCount());
        assertEquals(0, report.summary().correctedCount());
        assertEquals(6, report.summary().leftOutCount());
        assertEquals(0, report.summary().totalAcceptedCount());
        assertTrue(report.summary().isBalanced());

        assertTrue(report.rows().get(0).leftOutReason().contains("INSURED"));
        assertTrue(report.rows().get(1).leftOutReason().contains("MFG_YR"));
        assertTrue(report.rows().get(2).leftOutReason().contains("IDV"));
        assertTrue(report.rows().get(3).leftOutReason().contains("END_DT"));
        assertTrue(report.rows().get(4).leftOutReason().contains("MOBILE"));
        assertTrue(report.rows().get(5).leftOutReason().contains("Expected 13 columns"));
    }

    @Test
    void handlesEmptyCsv() throws IOException {
        Path csv = writeCsv(List.of());

        PolicyImportReport report = loader.load(csv);

        assertEquals(0, report.summary().totalInputRows());
        assertEquals(0, report.summary().loadedCount());
        assertEquals(0, report.summary().correctedCount());
        assertEquals(0, report.summary().leftOutCount());
        assertTrue(report.rows().isEmpty());
        assertTrue(report.summary().isBalanced());
    }

    @Test
    void rejectsUnexpectedHeader() throws IOException {
        Path csv = writeCsv(List.of("WRONG_COL_1,WRONG_COL_2"));
        assertThrows(IllegalArgumentException.class, () -> loader.load(csv));
    }

    @Test
    void writesRowLevelReportWithSummary() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                "POL-3001,Aarav Sharma,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,2026-01-01,2026-12-31,Pune,20,ZERO_DEP",
                "POL-3002,,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,2026-01-01,2026-12-31,Pune,20,"
        ));

        PolicyImportReport report = loader.load(csv);
        Path out = tempDir.resolve("report.csv");
        loader.writeReport(report, out);

        List<String> lines = Files.readAllLines(out, StandardCharsets.UTF_8);
        assertTrue(lines.stream().anyMatch(l -> l.equals("# Total Input Rows: 2")));
        assertTrue(lines.stream().anyMatch(l -> l.equals("# LOADED: 1")));
        assertTrue(lines.stream().anyMatch(l -> l.equals("# LEFT_OUT: 1")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("1,POL-3001,LOADED,")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("2,POL-3002,LEFT_OUT,")));
    }

    @Test
    void supportsVerifiedDateFormatsAndRejectsInvalidDates() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                "POL-4001,Test User,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,01/02/26,31/01/27,Pune,20,",
                "POL-4002,Test User,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,18-Nov-2026,17-Nov-2027,Pune,20,",
                "POL-4003,Test User,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,1/2/2026,31/1/2027,Pune,20,",
                "POL-4004,Test User,9876543210,MH12AB1234,Maruti Swift,2021,450000,OD,31/02/2026,31/12/2026,Pune,20,"
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(4, report.summary().totalInputRows());
        assertEquals(3, report.summary().correctedCount());
        assertEquals(1, report.summary().leftOutCount());
        assertEquals(ImportStatus.CORRECTED, report.rows().get(0).status());
        assertEquals(ImportStatus.CORRECTED, report.rows().get(1).status());
        assertEquals(ImportStatus.CORRECTED, report.rows().get(2).status());
        assertEquals(ImportStatus.LEFT_OUT, report.rows().get(3).status());
        assertTrue(report.rows().get(3).leftOutReason().contains("Invalid START_DT"));
    }

    @Test
    void normalizesIdvCommasAndCurrencyPrefixesAndRejectsMalformedIdv() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                "POL-5001,Test User,9876543210,MH12AB1234,Maruti Swift,2021,\"4,50,000\",OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-5002,Test User,9876543210,MH12AB1234,Maruti Swift,2021,Rs.450000,OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-5003,Test User,9876543210,MH12AB1234,Maruti Swift,2021,INR 450000,OD,2026-01-01,2026-12-31,Pune,20,",
                "POL-5004,Test User,9876543210,MH12AB1234,Maruti Swift,2021,Rs.ABC,OD,2026-01-01,2026-12-31,Pune,20,"
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(4, report.summary().totalInputRows());
        assertEquals(3, report.summary().correctedCount());
        assertEquals(1, report.summary().leftOutCount());
        assertTrue(report.rows().get(0).correctionDetails().contains("Normalized IDV formatting"));
        assertTrue(report.rows().get(1).correctionDetails().contains("Normalized IDV formatting"));
        assertTrue(report.rows().get(2).correctionDetails().contains("Normalized IDV formatting"));
        assertEquals("Invalid IDV", report.rows().get(3).leftOutReason());
    }

    @Test
    void flagsTwoDigitMfgYrAsAmbiguousLeftOut() throws IOException {
        Path csv = writeCsv(List.of(
                HEADER,
                "POL-6001,Test User,9876543210,MH12AB1234,Maruti Swift,24,450000,OD,2026-01-01,2026-12-31,Pune,20,"
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(1, report.summary().leftOutCount());
        assertTrue(report.rows().get(0).leftOutReason().contains("Ambiguous 2-digit MFG_YR"));
    }

    @Test
    void handlesQuotedFieldsEscapedQuotesUtf8BomAndBlankLines() throws IOException {
        Path csv = writeCsv(List.of(
                "\uFEFF" + HEADER,
                "POL-7001,\"Sharma, Aarav\",9876543210,MH12AB1234,\"Maruti \"\"Swift\"\"\",2021,450000,OD,2026-01-01,2026-12-31,Pune,20,",
                ""
        ));

        PolicyImportReport report = loader.load(csv);

        assertEquals(2, report.summary().totalInputRows());
        assertEquals(1, report.summary().loadedCount());
        assertEquals(1, report.summary().leftOutCount());
        assertEquals("Blank row", report.rows().get(1).leftOutReason());
    }

    private Path writeCsv(List<String> lines) throws IOException {
        Path file = tempDir.resolve("synthetic-policies.csv");
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }
}
