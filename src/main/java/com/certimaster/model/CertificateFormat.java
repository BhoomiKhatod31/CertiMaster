package com.certimaster.model;

/**
 * Supported output formats for a generated certificate.
 */
public enum CertificateFormat {

    PNG("PNG Image", "png"),
    PDF("PDF Document", "pdf"),
    SVG("SVG Vector", "svg");

    private final String displayName;
    private final String extension;

    CertificateFormat(String displayName, String extension) {
        this.displayName = displayName;
        this.extension = extension;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getExtension() {
        return extension;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
