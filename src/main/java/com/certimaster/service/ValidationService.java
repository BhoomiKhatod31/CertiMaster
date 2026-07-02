package com.certimaster.service;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.slf4j.Logger;

import com.certimaster.model.Recipient;
import com.certimaster.util.CSVUtil;
import com.certimaster.util.LoggerUtil;
import com.certimaster.util.SVGUtil;

/**
 * Validates recipient CSV data and SVG templates before certificate
 * generation is permitted: missing required values, duplicate unique IDs,
 * malformed email addresses, malformed SVG, and templates with no
 * recognized placeholders.
 */
public class ValidationService {

    private static final Logger LOGGER = LoggerUtil.getLogger(ValidationService.class);

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$");

    /**
     * Validates a CSV file's header row against the required columns.
     *
     * @param csvFile the CSV file to check
     * @return the validation result (errors if required headers are missing)
     */
    public ValidationResult validateCsvHeaders(Path csvFile) {
        ValidationResult result = new ValidationResult();
        try {
            List<String> headers = CSVUtil.readHeaders(csvFile);
            List<String> missing = CSVUtil.findMissingHeaders(headers);
            for (String header : missing) {
                result.addError("Missing required CSV column: \"" + header + "\"");
            }
        } catch (Exception e) {
            LOGGER.error("Failed to read CSV headers from {}: {}", csvFile, e.getMessage(), e);
            result.addError("Could not read CSV file: " + e.getMessage());
        }
        return result;
    }

    /**
     * Validates a list of already-parsed recipients: missing required
     * field values, duplicate unique IDs, and malformed email addresses.
     *
     * @param recipients the recipients to validate
     * @return the validation result
     */
    public ValidationResult validateRecipients(List<Recipient> recipients) {
        ValidationResult result = new ValidationResult();

        if (recipients == null || recipients.isEmpty()) {
            result.addError("No recipient records were found in the CSV file.");
            return result;
        }

        Set<String> duplicateIds = CSVUtil.findDuplicateIds(recipients);
        if (!duplicateIds.isEmpty()) {
            result.addError("Duplicate Unique ID(s) found: " + String.join(", ", duplicateIds));
        }

        int rowNumber = 1;
        for (Recipient recipient : recipients) {
            rowNumber++; // account for header row, 1-based data rows
            if (!recipient.hasAllRequiredFields()) {
                result.addError("Row " + rowNumber + " (" + safeLabel(recipient) + "): one or more required fields are missing.");
            }
            String email = recipient.getEmail();
            if (email != null && !email.isBlank() && !EMAIL_PATTERN.matcher(email.trim()).matches()) {
                result.addWarning("Row " + rowNumber + " (" + safeLabel(recipient) + "): email address looks invalid (\"" + email + "\").");
            }
        }

        LOGGER.info("Validated {} recipient record(s): {} error(s), {} warning(s)",
                recipients.size(), result.getErrors().size(), result.getWarnings().size());
        return result;
    }

    /**
     * Validates an SVG template's well-formedness and checks whether it
     * contains any recognized {@code {{PLACEHOLDER}}} tokens.
     *
     * @param svgContent the SVG markup to validate
     * @return the validation result
     */
    public ValidationResult validateSvgTemplate(String svgContent) {
        ValidationResult result = new ValidationResult();

        if (!SVGUtil.isValidSvg(svgContent)) {
            result.addError("The uploaded file is not a well-formed SVG document.");
            return result;
        }

        Set<String> placeholders = SVGUtil.extractPlaceholders(svgContent);
        if (placeholders.isEmpty()) {
            result.addWarning("No {{PLACEHOLDER}} tokens were found in this template; "
                    + "generated certificates will look identical for every recipient.");
        }

        return result;
    }

    private String safeLabel(Recipient recipient) {
        String name = recipient.getName();
        return (name == null || name.isBlank()) ? "unnamed" : name;
    }
}
