package com.certimaster.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents the outcome of a validation pass (CSV data or SVG template):
 * whether the input is valid overall, plus any collected error and
 * warning messages.
 * <p>
 * Errors indicate the input cannot safely proceed (e.g. missing required
 * fields, duplicate IDs, malformed SVG). Warnings indicate the input is
 * usable but may not behave as expected (e.g. an SVG template with no
 * recognized placeholders).
 * </p>
 */
public final class ValidationResult {

    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    /**
     * Records an error message. Presence of any error means
     * {@link #isValid()} returns {@code false}.
     *
     * @param message the error description
     */
    public void addError(String message) {
        if (message != null && !message.isBlank()) {
            errors.add(message);
        }
    }

    /**
     * Records a non-fatal warning message.
     *
     * @param message the warning description
     */
    public void addWarning(String message) {
        if (message != null && !message.isBlank()) {
            warnings.add(message);
        }
    }

    /**
     * Returns {@code true} if no errors were recorded (warnings do not
     * affect validity).
     *
     * @return {@code true} if the validated input is usable
     */
    public boolean isValid() {
        return errors.isEmpty();
    }

    /**
     * Returns an unmodifiable view of the recorded error messages.
     *
     * @return the errors, in the order they were added
     */
    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    /**
     * Returns an unmodifiable view of the recorded warning messages.
     *
     * @return the warnings, in the order they were added
     */
    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    /**
     * Merges another result's errors and warnings into this one.
     *
     * @param other the result to merge in; ignored if {@code null}
     */
    public void merge(ValidationResult other) {
        if (other == null) {
            return;
        }
        errors.addAll(other.errors);
        warnings.addAll(other.warnings);
    }

    @Override
    public String toString() {
        return "ValidationResult{valid=" + isValid() + ", errors=" + errors + ", warnings=" + warnings + '}';
    }
}
