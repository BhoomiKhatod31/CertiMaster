package com.certimaster.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a single certificate generation job and its outcome.
 * <p>
 * A {@code Certificate} links a {@link Recipient} to the template used,
 * the output file produced, the requested {@link CertificateFormat}, and
 * the resulting {@link CertificateStatus}. Instances are created before
 * generation begins (status {@code PENDING}) and updated as generation
 * proceeds, making them suitable for binding to progress UI.
 * </p>
 */
public class Certificate {

    private final StringProperty id = new SimpleStringProperty(this, "id", "");
    private final ObjectProperty<Recipient> recipient = new SimpleObjectProperty<>(this, "recipient");
    private final StringProperty templatePath = new SimpleStringProperty(this, "templatePath", "");
    private final StringProperty outputPath = new SimpleStringProperty(this, "outputPath", "");
    private final ObjectProperty<CertificateFormat> format =
            new SimpleObjectProperty<>(this, "format", CertificateFormat.PNG);
    private final ObjectProperty<LocalDateTime> generatedDate =
            new SimpleObjectProperty<>(this, "generatedDate");
    private final ObjectProperty<CertificateStatus> status =
            new SimpleObjectProperty<>(this, "status", CertificateStatus.PENDING);
    private final StringProperty errorMessage = new SimpleStringProperty(this, "errorMessage", "");

    /**
     * Creates a new certificate job with a freshly generated ID and
     * {@link CertificateStatus#PENDING} status.
     */
    public Certificate() {
        setId(UUID.randomUUID().toString());
    }

    /**
     * Creates a new certificate job for the given recipient and template.
     *
     * @param recipient    the recipient this certificate is for
     * @param templatePath path to the SVG template used
     * @param format       the desired output format
     */
    public Certificate(Recipient recipient, String templatePath, CertificateFormat format) {
        this();
        setRecipient(recipient);
        setTemplatePath(templatePath);
        setFormat(format);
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

    // ===================== recipient =====================
    public Recipient getRecipient() {
        return recipient.get();
    }

    public void setRecipient(Recipient value) {
        recipient.set(value);
    }

    public ObjectProperty<Recipient> recipientProperty() {
        return recipient;
    }

    // ===================== templatePath =====================
    public String getTemplatePath() {
        return templatePath.get();
    }

    public void setTemplatePath(String value) {
        templatePath.set(value == null ? "" : value);
    }

    public StringProperty templatePathProperty() {
        return templatePath;
    }

    // ===================== outputPath =====================
    public String getOutputPath() {
        return outputPath.get();
    }

    public void setOutputPath(String value) {
        outputPath.set(value == null ? "" : value);
    }

    public StringProperty outputPathProperty() {
        return outputPath;
    }

    // ===================== format =====================
    public CertificateFormat getFormat() {
        return format.get();
    }

    public void setFormat(CertificateFormat value) {
        format.set(value == null ? CertificateFormat.PNG : value);
    }

    public ObjectProperty<CertificateFormat> formatProperty() {
        return format;
    }

    // ===================== generatedDate =====================
    public LocalDateTime getGeneratedDate() {
        return generatedDate.get();
    }

    public void setGeneratedDate(LocalDateTime value) {
        generatedDate.set(value);
    }

    public ObjectProperty<LocalDateTime> generatedDateProperty() {
        return generatedDate;
    }

    // ===================== status =====================
    public CertificateStatus getStatus() {
        return status.get();
    }

    public void setStatus(CertificateStatus value) {
        status.set(value == null ? CertificateStatus.PENDING : value);
    }

    public ObjectProperty<CertificateStatus> statusProperty() {
        return status;
    }

    // ===================== errorMessage =====================
    public String getErrorMessage() {
        return errorMessage.get();
    }

    public void setErrorMessage(String value) {
        errorMessage.set(value == null ? "" : value);
    }

    public StringProperty errorMessageProperty() {
        return errorMessage;
    }

    /**
     * Convenience method to mark this certificate as successfully generated.
     *
     * @param outputPath the path of the file that was written
     */
    public void markSuccess(String outputPath) {
        setOutputPath(outputPath);
        setStatus(CertificateStatus.SUCCESS);
        setGeneratedDate(LocalDateTime.now());
        setErrorMessage("");
    }

    /**
     * Convenience method to mark this certificate as failed.
     *
     * @param reason a human-readable failure reason
     */
    public void markFailure(String reason) {
        setStatus(CertificateStatus.FAILURE);
        setGeneratedDate(LocalDateTime.now());
        setErrorMessage(reason == null ? "Unknown error" : reason);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Certificate other)) {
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
        return "Certificate{" +
                "id='" + getId() + '\'' +
                ", recipient=" + (getRecipient() != null ? getRecipient().getUniqueId() : "null") +
                ", templatePath='" + getTemplatePath() + '\'' +
                ", outputPath='" + getOutputPath() + '\'' +
                ", format=" + getFormat() +
                ", generatedDate=" + getGeneratedDate() +
                ", status=" + getStatus() +
                ", errorMessage='" + getErrorMessage() + '\'' +
                '}';
    }
}
