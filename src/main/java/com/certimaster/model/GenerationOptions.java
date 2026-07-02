package com.certimaster.model;

/**
 * Configuration for a single certificate generation pass: desired output
 * format, and optional QR code, digital signature, and watermark overlays.
 * <p>
 * A plain mutable configuration object (not a JavaFX-property bean) since
 * it is built once per generation run from the UI's current control state
 * and passed straight into {@code CertificateService}.
 * </p>
 */
public class GenerationOptions {

    private CertificateFormat format = CertificateFormat.PNG;

    private boolean includeQrCode = false;
    private String verificationUrlBase = "https://verify.certimaster.example/cert";
    private int qrSizePx = 120;

    private boolean includeSignature = false;
    private String signatureImagePath = "";
    private double signatureOpacity = 1.0;
    private int signatureWidthPx = 160;

    private boolean includeWatermark = false;
    private String watermarkText = "";
    private double watermarkOpacity = 0.15;

    public CertificateFormat getFormat() {
        return format;
    }

    public void setFormat(CertificateFormat format) {
        this.format = format == null ? CertificateFormat.PNG : format;
    }

    public boolean isIncludeQrCode() {
        return includeQrCode;
    }

    public void setIncludeQrCode(boolean includeQrCode) {
        this.includeQrCode = includeQrCode;
    }

    public String getVerificationUrlBase() {
        return verificationUrlBase;
    }

    public void setVerificationUrlBase(String verificationUrlBase) {
        this.verificationUrlBase = verificationUrlBase == null ? "" : verificationUrlBase;
    }

    public int getQrSizePx() {
        return qrSizePx;
    }

    public void setQrSizePx(int qrSizePx) {
        this.qrSizePx = qrSizePx <= 0 ? 120 : qrSizePx;
    }

    public boolean isIncludeSignature() {
        return includeSignature;
    }

    public void setIncludeSignature(boolean includeSignature) {
        this.includeSignature = includeSignature;
    }

    public String getSignatureImagePath() {
        return signatureImagePath;
    }

    public void setSignatureImagePath(String signatureImagePath) {
        this.signatureImagePath = signatureImagePath == null ? "" : signatureImagePath;
    }

    public double getSignatureOpacity() {
        return signatureOpacity;
    }

    public void setSignatureOpacity(double signatureOpacity) {
        this.signatureOpacity = Math.max(0.0, Math.min(1.0, signatureOpacity));
    }

    public int getSignatureWidthPx() {
        return signatureWidthPx;
    }

    public void setSignatureWidthPx(int signatureWidthPx) {
        this.signatureWidthPx = signatureWidthPx <= 0 ? 160 : signatureWidthPx;
    }

    public boolean isIncludeWatermark() {
        return includeWatermark;
    }

    public void setIncludeWatermark(boolean includeWatermark) {
        this.includeWatermark = includeWatermark;
    }

    public String getWatermarkText() {
        return watermarkText;
    }

    public void setWatermarkText(String watermarkText) {
        this.watermarkText = watermarkText == null ? "" : watermarkText;
    }

    public double getWatermarkOpacity() {
        return watermarkOpacity;
    }

    public void setWatermarkOpacity(double watermarkOpacity) {
        this.watermarkOpacity = Math.max(0.0, Math.min(1.0, watermarkOpacity));
    }

    @Override
    public String toString() {
        return "GenerationOptions{format=" + format
                + ", includeQrCode=" + includeQrCode
                + ", includeSignature=" + includeSignature
                + ", includeWatermark=" + includeWatermark + '}';
    }
}
