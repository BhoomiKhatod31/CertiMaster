package com.certimaster.model;

import java.util.Objects;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a single certificate recipient imported from a CSV file.
 * <p>
 * Fields map directly to the required CSV columns: Name, College, Rank,
 * Department, Event, Certificate Type, Date, Unique ID, and Email.
 * All fields are exposed as JavaFX {@link StringProperty} instances so
 * instances can be bound directly to a {@code TableView} and edited
 * in-place without manual synchronization.
 * </p>
 * <p>
 * Equality and hash code are based solely on {@link #uniqueId}, since
 * that column is guaranteed (via validation) to be unique per recipient
 * and is the natural identity key for this entity.
 * </p>
 */
public class Recipient {

    private final StringProperty name = new SimpleStringProperty(this, "name", "");
    private final StringProperty college = new SimpleStringProperty(this, "college", "");
    private final StringProperty rank = new SimpleStringProperty(this, "rank", "");
    private final StringProperty department = new SimpleStringProperty(this, "department", "");
    private final StringProperty event = new SimpleStringProperty(this, "event", "");
    private final StringProperty certificateType = new SimpleStringProperty(this, "certificateType", "");
    private final StringProperty date = new SimpleStringProperty(this, "date", "");
    private final StringProperty uniqueId = new SimpleStringProperty(this, "uniqueId", "");
    private final StringProperty email = new SimpleStringProperty(this, "email", "");

    /**
     * Creates an empty recipient with all fields defaulted to blank strings.
     */
    public Recipient() {
        // No-arg constructor required for FXML/reflection-friendly frameworks.
    }

    /**
     * Creates a fully populated recipient.
     *
     * @param name            recipient's full name
     * @param college         recipient's college or institution
     * @param rank            recipient's rank/position (e.g. "1st", "Gold")
     * @param department      recipient's department
     * @param event           the event the certificate relates to
     * @param certificateType the type of certificate (e.g. "Participation", "Winner")
     * @param date            the certificate issue date, as free text (e.g. "2026-06-01")
     * @param uniqueId        a unique identifier for this recipient/certificate
     * @param email           recipient's email address
     */
    public Recipient(String name, String college, String rank, String department, String event,
                      String certificateType, String date, String uniqueId, String email) {
        setName(name);
        setCollege(college);
        setRank(rank);
        setDepartment(department);
        setEvent(event);
        setCertificateType(certificateType);
        setDate(date);
        setUniqueId(uniqueId);
        setEmail(email);
    }

    // ===================== name =====================
    public String getName() {
        return name.get();
    }

    public void setName(String value) {
        name.set(value == null ? "" : value);
    }

    public StringProperty nameProperty() {
        return name;
    }

    // ===================== college =====================
    public String getCollege() {
        return college.get();
    }

    public void setCollege(String value) {
        college.set(value == null ? "" : value);
    }

    public StringProperty collegeProperty() {
        return college;
    }

    // ===================== rank =====================
    public String getRank() {
        return rank.get();
    }

    public void setRank(String value) {
        rank.set(value == null ? "" : value);
    }

    public StringProperty rankProperty() {
        return rank;
    }

    // ===================== department =====================
    public String getDepartment() {
        return department.get();
    }

    public void setDepartment(String value) {
        department.set(value == null ? "" : value);
    }

    public StringProperty departmentProperty() {
        return department;
    }

    // ===================== event =====================
    public String getEvent() {
        return event.get();
    }

    public void setEvent(String value) {
        event.set(value == null ? "" : value);
    }

    public StringProperty eventProperty() {
        return event;
    }

    // ===================== certificateType =====================
    public String getCertificateType() {
        return certificateType.get();
    }

    public void setCertificateType(String value) {
        certificateType.set(value == null ? "" : value);
    }

    public StringProperty certificateTypeProperty() {
        return certificateType;
    }

    // ===================== date =====================
    public String getDate() {
        return date.get();
    }

    public void setDate(String value) {
        date.set(value == null ? "" : value);
    }

    public StringProperty dateProperty() {
        return date;
    }

    // ===================== uniqueId =====================
    public String getUniqueId() {
        return uniqueId.get();
    }

    public void setUniqueId(String value) {
        uniqueId.set(value == null ? "" : value);
    }

    public StringProperty uniqueIdProperty() {
        return uniqueId;
    }

    // ===================== email =====================
    public String getEmail() {
        return email.get();
    }

    public void setEmail(String value) {
        email.set(value == null ? "" : value);
    }

    public StringProperty emailProperty() {
        return email;
    }

    /**
     * Returns {@code true} if every required field (all fields except
     * nothing - all nine columns are required) is non-blank.
     *
     * @return {@code true} if the recipient has no missing required values
     */
    public boolean hasAllRequiredFields() {
        return isNotBlank(getName()) && isNotBlank(getCollege()) && isNotBlank(getRank())
                && isNotBlank(getDepartment()) && isNotBlank(getEvent()) && isNotBlank(getCertificateType())
                && isNotBlank(getDate()) && isNotBlank(getUniqueId()) && isNotBlank(getEmail());
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Recipient other)) {
            return false;
        }
        return Objects.equals(getUniqueId(), other.getUniqueId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getUniqueId());
    }

    @Override
    public String toString() {
        return "Recipient{" +
                "name='" + getName() + '\'' +
                ", college='" + getCollege() + '\'' +
                ", rank='" + getRank() + '\'' +
                ", department='" + getDepartment() + '\'' +
                ", event='" + getEvent() + '\'' +
                ", certificateType='" + getCertificateType() + '\'' +
                ", date='" + getDate() + '\'' +
                ", uniqueId='" + getUniqueId() + '\'' +
                ", email='" + getEmail() + '\'' +
                '}';
    }
}
