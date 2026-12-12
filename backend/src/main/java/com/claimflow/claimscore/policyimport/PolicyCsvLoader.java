package com.claimflow.claimscore.policyimport;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Read-only background loader for client policy CSV files.
 * Validates each row, applies only safe formatting normalizations,
 * and produces a row-level report and summary without database persistence.
 */
@Slf4j
public class PolicyCsvLoader {

    public static final List<String> EXPECTED_COLUMNS = List.of(
            "POL_NO", "INSURED", "MOBILE", "REG_NO", "MAKE_MODEL",
            "MFG_YR", "IDV", "COVER", "START_DT", "END_DT",
            "BRANCH", "NCB", "ADDON"
    );

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final List<DateTimeFormatter> ACCEPTED_ALT_DATES = List.of(
            strictDate("d/M/uuuu"),
            strictDate("d-M-uuuu"),
            strictDate("d/M/uu"),
            strictDate("d-MMM-uuuu")
    );

    private static DateTimeFormatter strictDate(String pattern) {
        return new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(pattern)
                .toFormatter(Locale.ENGLISH)
                .withResolverStyle(ResolverStyle.STRICT);
    }

    /**
     * Reads the CSV file at {@code csvPath}, processes each data row, and returns a full report.
     */
    public PolicyImportReport load(Path csvPath) throws IOException {
        if (csvPath == null || !Files.exists(csvPath)) {
            throw new IllegalArgumentException("CSV file does not exist: " + csvPath);
        }

        List<PolicyRowResult> results = new ArrayList<>();
        int loaded = 0;
        int corrected = 0;
        int leftOut = 0;

        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                log.info("Policy CSV is empty: {}", csvPath.getFileName());
                return new PolicyImportReport(new PolicyImportSummary(0, 0, 0, 0, 0), results);
            }

            List<String> headers = parseCsvLine(stripBom(headerLine));
            if (!headers.equals(EXPECTED_COLUMNS)) {
                throw new IllegalArgumentException("Unexpected CSV header columns: " + headers);
            }

            String line;
            int rowNumber = 0;
            while ((line = reader.readLine()) != null) {
                rowNumber++;
                PolicyRowResult result = processRow(rowNumber, line);
                results.add(result);
                switch (result.status()) {
                    case LOADED -> loaded++;
                    case CORRECTED -> corrected++;
                    case LEFT_OUT -> leftOut++;
                }
            }
        }

        int total = loaded + corrected + leftOut;
        int accepted = loaded + corrected;
        PolicyImportSummary summary = new PolicyImportSummary(total, loaded, corrected, leftOut, accepted);
        log.info("Completed policy CSV load: total={}, loaded={}, corrected={}, leftOut={}",
                total, loaded, corrected, leftOut);
        return new PolicyImportReport(summary, results);
    }

    /**
     * Writes the summary and row-level report to {@code outputPath} in CSV format.
     */
    public void writeReport(PolicyImportReport report, Path outputPath) throws IOException {
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }
        PolicyImportSummary s = report.summary();
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("# Policy Import Summary");
            writer.newLine();
            writer.write("# Total Input Rows: " + s.totalInputRows());
            writer.newLine();
            writer.write("# LOADED: " + s.loadedCount());
            writer.newLine();
            writer.write("# CORRECTED: " + s.correctedCount());
            writer.newLine();
            writer.write("# LEFT_OUT: " + s.leftOutCount());
            writer.newLine();
            writer.write("# Total Accepted: " + s.totalAcceptedCount());
            writer.newLine();
            writer.write("ROW_NUMBER,POLICY_NUMBER,STATUS,CORRECTION_DETAILS,LEFT_OUT_REASON");
            writer.newLine();
            for (PolicyRowResult r : report.rows()) {
                writer.write(r.rowNumber() + ","
                        + escapeCsv(r.policyNumber()) + ","
                        + r.status().name() + ","
                        + escapeCsv(r.correctionDetails()) + ","
                        + escapeCsv(r.leftOutReason()));
                writer.newLine();
            }
        }
    }

    private PolicyRowResult processRow(int rowNumber, String rawLine) {
        if (rawLine.isBlank()) {
            return new PolicyRowResult(rowNumber, "", ImportStatus.LEFT_OUT, "", "Blank row");
        }

        List<String> fields = parseCsvLine(rawLine);
        if (fields.size() != EXPECTED_COLUMNS.size()) {
            String polNo = fields.isEmpty() ? "" : fields.get(0).trim();
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Expected " + EXPECTED_COLUMNS.size() + " columns but found " + fields.size());
        }

        List<String> corrections = new ArrayList<>();

        String polNo = normalizeTrim(fields.get(0), "POL_NO", corrections);
        String insured = normalizeTrim(fields.get(1), "INSURED", corrections);
        String mobile = normalizeMobile(fields.get(2), corrections);
        String regNo = normalizeRegNo(fields.get(3), corrections);
        String makeModel = normalizeTrim(fields.get(4), "MAKE_MODEL", corrections);
        String mfgYr = normalizeTrim(fields.get(5), "MFG_YR", corrections);
        String idv = normalizeTrim(fields.get(6), "IDV", corrections);
        String cover = normalizeTrim(fields.get(7), "COVER", corrections);
        String startDtRaw = normalizeTrim(fields.get(8), "START_DT", corrections);
        String endDtRaw = normalizeTrim(fields.get(9), "END_DT", corrections);
        String branch = normalizeTrim(fields.get(10), "BRANCH", corrections);
        String ncbRaw = normalizeTrim(fields.get(11), "NCB", corrections);
        normalizeTrim(fields.get(12), "ADDON", corrections);

        List<String> missing = new ArrayList<>();
        if (polNo.isEmpty()) missing.add("POL_NO");
        if (insured.isEmpty()) missing.add("INSURED");
        if (regNo.isEmpty()) missing.add("REG_NO");
        if (makeModel.isEmpty()) missing.add("MAKE_MODEL");
        if (mfgYr.isEmpty()) missing.add("MFG_YR");
        if (cover.isEmpty()) missing.add("COVER");
        if (startDtRaw.isEmpty()) missing.add("START_DT");
        if (endDtRaw.isEmpty()) missing.add("END_DT");
        if (branch.isEmpty()) missing.add("BRANCH");
        if (ncbRaw.isEmpty()) missing.add("NCB");

        if (!missing.isEmpty()) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Missing required field(s): " + String.join(", ", missing));
        }

        if (!isValidYear(mfgYr)) {
            String reason = mfgYr.matches("\\d{2}")
                    ? "Ambiguous 2-digit MFG_YR (requires client clarification): " + mfgYr
                    : "Invalid MFG_YR: " + mfgYr;
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "", reason);
        }

        if (!idv.isEmpty() && !parseAndNormalizeIdv(idv, corrections)) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Invalid IDV");
        }

        LocalDate startDate = parseDate(startDtRaw, "START_DT", corrections);
        if (startDate == null) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Invalid START_DT format");
        }

        LocalDate endDate = parseDate(endDtRaw, "END_DT", corrections);
        if (endDate == null) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Invalid END_DT format");
        }

        if (endDate.isBefore(startDate)) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "END_DT is before START_DT");
        }

        if (!isValidNcb(ncbRaw, corrections)) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Invalid NCB value");
        }

        if (!mobile.isEmpty() && !mobile.matches("\\d{10,15}")) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.LEFT_OUT, "",
                    "Invalid MOBILE format");
        }

        if (!corrections.isEmpty()) {
            return new PolicyRowResult(rowNumber, polNo, ImportStatus.CORRECTED,
                    String.join("; ", corrections), "");
        }

        return new PolicyRowResult(rowNumber, polNo, ImportStatus.LOADED, "", "");
    }

    private String normalizeTrim(String value, String fieldName, List<String> corrections) {
        String trimmed = value.trim();
        if (!trimmed.equals(value)) {
            corrections.add("Trimmed whitespace in " + fieldName);
        }
        return trimmed;
    }

    private String normalizeMobile(String value, List<String> corrections) {
        String trimmed = value.trim();
        String cleaned = trimmed.replaceAll("[\\s-]+", "");
        if (!cleaned.equals(value)) {
            corrections.add("Normalized MOBILE formatting");
        }
        return cleaned;
    }

    private String normalizeRegNo(String value, List<String> corrections) {
        String trimmed = value.trim();
        String normalized = trimmed.toUpperCase().replaceAll("\\s+", "");
        if (!normalized.equals(value)) {
            corrections.add("Normalized REG_NO formatting");
        }
        return normalized;
    }

    private boolean isValidYear(String mfgYr) {
        try {
            int year = Integer.parseInt(mfgYr);
            return year >= 1900 && year <= 2100;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean parseAndNormalizeIdv(String value, List<String> corrections) {
        String cleaned = value.trim()
                .replaceAll("(?i)^(?:rs\\.?|inr|₹)\\s*", "")
                .replace(",", "")
                .trim();
        if (!cleaned.matches("\\d+(\\.\\d+)?")) {
            return false;
        }
        try {
            if (new BigDecimal(cleaned).compareTo(BigDecimal.ZERO) < 0) {
                return false;
            }
            if (!cleaned.equals(value)) {
                corrections.add("Normalized IDV formatting");
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private LocalDate parseDate(String value, String fieldName, List<String> corrections) {
        try {
            return LocalDate.parse(value, ISO_DATE);
        } catch (DateTimeParseException ignored) {
            for (DateTimeFormatter fmt : ACCEPTED_ALT_DATES) {
                try {
                    LocalDate parsed = LocalDate.parse(value, fmt);
                    corrections.add("Normalized " + fieldName + " to ISO-8601");
                    return parsed;
                } catch (DateTimeParseException ignoredAlt) {
                    // try next format
                }
            }
            return null;
        }
    }

    private boolean isValidNcb(String ncbRaw, List<String> corrections) {
        String value = ncbRaw;
        if (value.endsWith("%")) {
            value = value.substring(0, value.length() - 1).trim();
            corrections.add("Stripped '%' from NCB");
        }
        try {
            int ncb = Integer.parseInt(value);
            return ncb >= 0 && ncb <= 100;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static String stripBom(String s) {
        return s.startsWith("\uFEFF") ? s.substring(1) : s;
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
