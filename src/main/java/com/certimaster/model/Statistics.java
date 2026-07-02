package com.certimaster.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

/**
 * Aggregated statistics across one or more certificate generation runs:
 * totals, average generation time, and breakdowns by department,
 * certificate type, and event. Used to power the statistics summary in
 * the History screen and the "Export Statistics CSV" feature.
 */
public class Statistics {

    private final IntegerProperty totalGenerated = new SimpleIntegerProperty(this, "totalGenerated", 0);
    private final IntegerProperty totalSuccess = new SimpleIntegerProperty(this, "totalSuccess", 0);
    private final IntegerProperty totalFailure = new SimpleIntegerProperty(this, "totalFailure", 0);
    private final ObjectProperty<Double> averageGenerationTimeMillis =
            new SimpleObjectProperty<>(this, "averageGenerationTimeMillis", 0.0);
    private final ObjectProperty<LocalDateTime> lastGenerationDate =
            new SimpleObjectProperty<>(this, "lastGenerationDate");

    private final Map<String, Integer> byDepartment = new LinkedHashMap<>();
    private final Map<String, Integer> byCertificateType = new LinkedHashMap<>();
    private final Map<String, Integer> byEvent = new LinkedHashMap<>();

    public Statistics() {
        // Defaults applied via field initializers above.
    }

    // ===================== totalGenerated =====================
    public int getTotalGenerated() {
        return totalGenerated.get();
    }

    public void setTotalGenerated(int value) {
        totalGenerated.set(value);
    }

    public IntegerProperty totalGeneratedProperty() {
        return totalGenerated;
    }

    // ===================== totalSuccess =====================
    public int getTotalSuccess() {
        return totalSuccess.get();
    }

    public void setTotalSuccess(int value) {
        totalSuccess.set(value);
    }

    public IntegerProperty totalSuccessProperty() {
        return totalSuccess;
    }

    // ===================== totalFailure =====================
    public int getTotalFailure() {
        return totalFailure.get();
    }

    public void setTotalFailure(int value) {
        totalFailure.set(value);
    }

    public IntegerProperty totalFailureProperty() {
        return totalFailure;
    }

    // ===================== averageGenerationTimeMillis =====================
    public double getAverageGenerationTimeMillis() {
        return averageGenerationTimeMillis.get();
    }

    public void setAverageGenerationTimeMillis(double value) {
        averageGenerationTimeMillis.set(value);
    }

    public ObjectProperty<Double> averageGenerationTimeMillisProperty() {
        return averageGenerationTimeMillis;
    }

    // ===================== lastGenerationDate =====================
    public LocalDateTime getLastGenerationDate() {
        return lastGenerationDate.get();
    }

    public void setLastGenerationDate(LocalDateTime value) {
        lastGenerationDate.set(value);
    }

    public ObjectProperty<LocalDateTime> lastGenerationDateProperty() {
        return lastGenerationDate;
    }

    // ===================== breakdown maps =====================

    public Map<String, Integer> getByDepartment() {
        return byDepartment;
    }

    public Map<String, Integer> getByCertificateType() {
        return byCertificateType;
    }

    public Map<String, Integer> getByEvent() {
        return byEvent;
    }

    /**
     * Increments the recorded count for the given department by one,
     * creating the entry if it does not already exist.
     *
     * @param department the department name; ignored if {@code null}/blank
     */
    public void incrementDepartment(String department) {
        increment(byDepartment, department);
    }

    /**
     * Increments the recorded count for the given certificate type by one,
     * creating the entry if it does not already exist.
     *
     * @param certificateType the certificate type; ignored if {@code null}/blank
     */
    public void incrementCertificateType(String certificateType) {
        increment(byCertificateType, certificateType);
    }

    /**
     * Increments the recorded count for the given event by one, creating
     * the entry if it does not already exist.
     *
     * @param event the event name; ignored if {@code null}/blank
     */
    public void incrementEvent(String event) {
        increment(byEvent, event);
    }

    private void increment(Map<String, Integer> map, String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        map.merge(key, 1, Integer::sum);
    }

    /**
     * Recomputes {@link #getTotalGenerated()} from {@link #getTotalSuccess()}
     * and {@link #getTotalFailure()}.
     */
    public void recomputeTotalGenerated() {
        setTotalGenerated(getTotalSuccess() + getTotalFailure());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Statistics other)) {
            return false;
        }
        return getTotalGenerated() == other.getTotalGenerated()
                && getTotalSuccess() == other.getTotalSuccess()
                && getTotalFailure() == other.getTotalFailure()
                && Double.compare(getAverageGenerationTimeMillis(), other.getAverageGenerationTimeMillis()) == 0
                && Objects.equals(getLastGenerationDate(), other.getLastGenerationDate())
                && Objects.equals(byDepartment, other.byDepartment)
                && Objects.equals(byCertificateType, other.byCertificateType)
                && Objects.equals(byEvent, other.byEvent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTotalGenerated(), getTotalSuccess(), getTotalFailure(),
                getAverageGenerationTimeMillis(), getLastGenerationDate(), byDepartment, byCertificateType, byEvent);
    }

    @Override
    public String toString() {
        return "Statistics{" +
                "totalGenerated=" + getTotalGenerated() +
                ", totalSuccess=" + getTotalSuccess() +
                ", totalFailure=" + getTotalFailure() +
                ", averageGenerationTimeMillis=" + getAverageGenerationTimeMillis() +
                ", lastGenerationDate=" + getLastGenerationDate() +
                ", byDepartment=" + byDepartment +
                ", byCertificateType=" + byCertificateType +
                ", byEvent=" + byEvent +
                '}';
    }
}
