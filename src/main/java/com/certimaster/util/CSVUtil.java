package com.certimaster.util;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;

import com.certimaster.model.Recipient;

/**
 * Wraps Apache Commons CSV to parse recipient CSV files into
 * {@link Recipient} objects, and to write CSV files (used for statistics
 * export). Header matching is case-insensitive and tolerant of surrounding
 * whitespace.
 */
public final class CSVUtil {

    private static final Logger LOGGER = LoggerUtil.getLogger(CSVUtil.class);

    /** Required CSV header column names, in the order expected by the spec. */
    public static final List<String> REQUIRED_HEADERS = List.of(
            "Name", "College", "Rank", "Department", "Event", "Certificate Type", "Date", "Unique ID", "Email");

    private CSVUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Parses a CSV file into a list of {@link Recipient} objects.
     * <p>
     * The CSV must contain a header row with (at minimum) the columns
     * listed in {@link #REQUIRED_HEADERS}; column order does not matter
     * and matching is case-insensitive.
     * </p>
     *
     * @param csvFile the CSV file to parse
     * @return the parsed recipients, in file order
     * @throws IOException if the file cannot be read or parsed
     */
    public static List<Recipient> parseRecipients(Path csvFile) throws IOException {
        List<Recipient> recipients = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreSurroundingSpaces(true)
                .setTrim(true)
                .setIgnoreHeaderCase(true)
                .build();

        try (Reader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {

            for (CSVRecord record : parser) {
                Recipient recipient = new Recipient(
                        safeGet(record, "Name"),
                        safeGet(record, "College"),
                        safeGet(record, "Rank"),
                        safeGet(record, "Department"),
                        safeGet(record, "Event"),
                        safeGet(record, "Certificate Type"),
                        safeGet(record, "Date"),
                        safeGet(record, "Unique ID"),
                        safeGet(record, "Email"));
                recipients.add(recipient);
            }
        }

        LOGGER.info("Parsed {} recipient record(s) from {}", recipients.size(), csvFile);
        return recipients;
    }

    /**
     * Reads only the header row of a CSV file and returns the header names
     * as they appear in the file, trimmed.
     *
     * @param csvFile the CSV file to inspect
     * @return the list of header column names
     * @throws IOException if the file cannot be read
     */
    public static List<String> readHeaders(Path csvFile) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreSurroundingSpaces(true)
                .setTrim(true)
                .build();

        try (Reader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {
            return new ArrayList<>(parser.getHeaderNames());
        }
    }

    /**
     * Determines which of the {@link #REQUIRED_HEADERS} are missing from
     * the given set of actual header names (case-insensitive comparison).
     *
     * @param actualHeaders the headers found in the CSV file
     * @return the list of required headers that were not found; empty if all present
     */
    public static List<String> findMissingHeaders(List<String> actualHeaders) {
        Set<String> normalizedActual = new LinkedHashSet<>();
        for (String header : actualHeaders) {
            normalizedActual.add(header.trim().toLowerCase(Locale.ROOT));
        }

        List<String> missing = new ArrayList<>();
        for (String required : REQUIRED_HEADERS) {
            if (!normalizedActual.contains(required.toLowerCase(Locale.ROOT))) {
                missing.add(required);
            }
        }
        return missing;
    }

    /**
     * Finds unique IDs that appear more than once among the given recipients.
     *
     * @param recipients the recipients to check
     * @return the set of duplicate unique IDs (empty strings are ignored)
     */
    public static Set<String> findDuplicateIds(List<Recipient> recipients) {
        Set<String> seen = new LinkedHashSet<>();
        Set<String> duplicates = new LinkedHashSet<>();

        for (Recipient recipient : recipients) {
            String id = recipient.getUniqueId();
            if (id == null || id.isBlank()) {
                continue;
            }
            if (!seen.add(id)) {
                duplicates.add(id);
            }
        }
        return duplicates;
    }

    /**
     * Writes a simple two-column statistics CSV (label/value pairs) to the
     * given file, used by the "Export Statistics CSV" feature.
     *
     * @param outputFile the destination CSV file
     * @param rows       rows to write, each an array of {@code [label, value]}
     * @throws IOException if the write fails
     */
    public static void writeKeyValueCsv(Path outputFile, List<String[]> rows) throws IOException {
        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }
        try (var writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("Metric", "Value")
                     .build())) {
            for (String[] row : rows) {
                printer.printRecord((Object[]) row);
            }
        }
        LOGGER.info("Wrote statistics CSV to {}", outputFile);
    }

    private static String safeGet(CSVRecord record, String column) {
        try {
            if (record.isMapped(column)) {
                return record.get(column).trim();
            }
        } catch (IllegalArgumentException e) {
            LOGGER.debug("Column '{}' not present in CSV record", column);
        }
        return "";
    }
}
