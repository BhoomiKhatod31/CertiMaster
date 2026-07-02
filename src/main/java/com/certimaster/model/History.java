package com.certimaster.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a record of one completed (or cancelled) bulk certificate
 * generation run, suitable for display in the History screen's
 * {@code TableView} and for persistence as an audit trail.
 */
public class History {

    private final StringProperty id = new SimpleStringProperty(this, "id", "");
    private final ObjectProperty<LocalDateTime> timestamp = new SimpleObjectProperty<>(this, "timestamp");
    private final StringProperty templateUsed = new SimpleStringProperty(this, "templateUsed", "");
    private final StringProperty csvUsed = new SimpleStringProperty(this, "csvUsed", "");
    private final IntegerProperty totalCount = new SimpleIntegerProperty(this, "totalCount", 0);
    private final IntegerProperty successCount = new SimpleIntegerProperty(this, "successCount", 0);
    private final IntegerProperty failureCount = new SimpleIntegerProperty(this, "failureCount", 0);
    private final LongProperty durationMillis = new SimpleLongProperty(this, "durationMillis", 0L);
    private final StringProperty logFilePath = new SimpleStringProperty(this, "logFilePath", "");

    public History() {
        setId(UUID.randomUUID().toString());
        setTimestamp(LocalDateTime.now());
    }

    public History(String templateUsed, String csvUsed, int totalCount, int successCount,
                    int failureCount, long durationMillis, String logFilePath) {
        this();
        setTemplateUsed(templateUsed);
        setCsvUsed(csvUsed);
        setTotalCount(totalCount);
        setSuccessCount(successCount);
        setFailureCount(failureCount);
        setDurationMillis(durationMillis);
        setLogFilePath(logFilePath);
    }

    // ===================== id =====================
    public String getId() {
        return id.get();
    }

    public void setId(String value) {
        id.set(value == null ? "" : value);
    }

    public StringProperty idProperty() {
        return id;
    }

    // ===================== timestamp =====================
    public LocalDateTime getTimestamp() {
        return timestamp.get();
    }

    public void setTimestamp(LocalDateTime value) {
        timestamp.set(value);
    }

    public ObjectProperty<LocalDateTime> timestampProperty() {
        return timestamp;
    }

    // ===================== templateUsed =====================
    public String getTemplateUsed() {
        return templateUsed.get();
    }

    public void setTemplateUsed(String value) {
        templateUsed.set(value == null ? "" : value);
    }

    public StringProperty templateUsedProperty() {
        return templateUsed;
    }

    // ===================== csvUsed =====================
    public String getCsvUsed() {
        return csvUsed.get();
    }

    public void setCsvUsed(String value) {
        csvUsed.set(value == null ? "" : value);
    }

    public StringProperty csvUsedProperty() {
        return csvUsed;
    }

    // ===================== totalCount =====================
    public int getTotalCount() {
        return totalCount.get();
    }

    public void setTotalCount(int value) {
        totalCount.set(value);
    }

    public IntegerProperty totalCountProperty() {
        return totalCount;
    }

    // ===================== successCount =====================
    public int getSuccessCount() {
        return successCount.get();
    }

    public void setSuccessCount(int value) {
        successCount.set(value);
    }

    public IntegerProperty successCountProperty() {
        return successCount;
    }

    // ===================== failureCount =====================
    public int getFailureCount() {
        return failureCount.get();
    }

    public void setFailureCount(int value) {
        failureCount.set(value);
    }

    public IntegerProperty failureCountProperty() {
        return failureCount;
    }

    // ===================== durationMillis =====================
    public long getDurationMillis() {
        return durationMillis.get();
    }

    public void setDurationMillis(long value) {
        durationMillis.set(value);
    }

    public LongProperty durationMillisProperty() {
        return durationMillis;
    }

    // ===================== logFilePath =====================
    public String getLogFilePath() {
        return logFilePath.get();
    }

    public void setLogFilePath(String value) {
        logFilePath.set(value == null ? "" : value);
    }

    public StringProperty logFilePathProperty() {
        return logFilePath;
    }

    /**
     * Returns the success rate of this run as a percentage (0-100),
     * or 0 if {@link #getTotalCount()} is zero.
     *
     * @return the success percentage
     */
    public double getSuccessRate() {
        if (getTotalCount() == 0) {
            return 0.0;
        }
        return (getSuccessCount() * 100.0) / getTotalCount();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof History other)) {
            return false;
        }
        return Objects.equals(getId(), other.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "History{" +
                "id='" + getId() + '\'' +
                ", timestamp=" + getTimestamp() +
                ", templateUsed='" + getTemplateUsed() + '\'' +
                ", csvUsed='" + getCsvUsed() + '\'' +
                ", totalCount=" + getTotalCount() +
                ", successCount=" + getSuccessCount() +
                ", failureCount=" + getFailureCount() +
                ", durationMillis=" + getDurationMillis() +
                ", logFilePath='" + getLogFilePath() + '\'' +
                '}';
    }
}
